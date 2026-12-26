package com.example.data.remote

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class SupabaseConfigStatus(
    val isConfigured: Boolean,
    val projectUrlDisplay: String,
    val statusSummary: String,
    val setupGuidance: String
)

data class SupabaseAuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String
)

/**
 * Primary Supabase (PostgreSQL + PostgREST + Auth + Private Storage) client for DARUL HIKAM01.
 *
 * Security boundaries:
 * - Reads ONLY the build-time publishable/anon key from BuildConfig (via .env / AI Studio Secrets).
 * - NEVER embeds or accepts a service_role / secret key in the Android client.
 * - All database authorization is enforced by PostgreSQL Row Level Security (RLS) policies
 *   defined in /supabase/migrations/0001_darul_hikam01_schema_and_rls.sql.
 * - When SUPABASE_URL or SUPABASE_PUBLISHABLE_KEY are still placeholders, clearly reports
 *   "Awaiting Configuration" without fabricating connections or server responses.
 */
class SupabaseBackendClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val rawUrl: String
        get() = BuildConfig.SUPABASE_URL.trim().trimEnd('/')

    private val rawPublishableKey: String
        get() = BuildConfig.SUPABASE_PUBLISHABLE_KEY.trim()

    @Volatile
    private var currentAccessToken: String? = null

    fun isConfigured(): Boolean {
        val url = rawUrl
        val key = rawPublishableKey
        val urlValid = url.startsWith("https://") &&
            !url.contains("YOUR_PROJECT_REF", ignoreCase = true) &&
            url.contains(".supabase.")
        val keyValid = key.isNotBlank() &&
            !key.contains("YOUR_SUPABASE_PUBLISHABLE_KEY", ignoreCase = true) &&
            !key.startsWith("sb_secret_", ignoreCase = true)
        return urlValid && keyValid
    }

    fun getConfigStatus(): SupabaseConfigStatus {
        return if (isConfigured()) {
            SupabaseConfigStatus(
                isConfigured = true,
                projectUrlDisplay = rawUrl,
                statusSummary = "Connected to Supabase PostgreSQL (RLS Protected)",
                setupGuidance = "Using publishable key via BuildConfig. Ensure 0001_darul_hikam01_schema_and_rls.sql is applied in Supabase SQL Editor."
            )
        } else {
            SupabaseConfigStatus(
                isConfigured = false,
                projectUrlDisplay = "Not configured (placeholder active)",
                statusSummary = "Awaiting Supabase Configuration",
                setupGuidance = "Add SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY in AI Studio Secrets (never service_role), then run supabase/migrations/0001_darul_hikam01_schema_and_rls.sql in your Supabase project."
            )
        }
    }

    fun setSessionToken(accessToken: String?) {
        currentAccessToken = accessToken?.takeIf { it.isNotBlank() }
    }

    /**
     * Authenticates a user against Supabase Auth (GoTrue) using email + password.
     */
    suspend fun signInWithEmailPassword(email: String, password: String): Result<SupabaseAuthSession> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext Result.failure(
                    IllegalStateException("Supabase is awaiting configuration. Add SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY in AI Studio Secrets.")
                )
            }
            try {
                val payload = JSONObject().apply {
                    put("email", email.trim())
                    put("password", password)
                }
                val request = Request.Builder()
                    .url("$rawUrl/auth/v1/token?grant_type=password")
                    .addHeader("apikey", rawPublishableKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val msg = runCatching {
                            JSONObject(bodyStr).optString("error_description")
                                .ifBlank { JSONObject(bodyStr).optString("msg", "Authentication failed (${response.code})") }
                        }.getOrDefault("Authentication failed (${response.code})")
                        return@withContext Result.failure(IllegalStateException(msg))
                    }
                    val json = JSONObject(bodyStr)
                    val accessToken = json.optString("access_token")
                    val refreshToken = json.optString("refresh_token")
                    val userObj = json.optJSONObject("user")
                    val session = SupabaseAuthSession(
                        accessToken = accessToken,
                        refreshToken = refreshToken,
                        userId = userObj?.optString("id").orEmpty(),
                        email = userObj?.optString("email", email.trim()).orEmpty()
                    )
                    currentAccessToken = accessToken
                    Result.success(session)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Sends a Supabase password recovery email.
     */
    suspend fun sendPasswordRecovery(email: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!isConfigured()) {
                return@withContext Result.failure(
                    IllegalStateException("Supabase Auth is awaiting configuration.")
                )
            }
            try {
                val payload = JSONObject().apply { put("email", email.trim()) }
                val request = Request.Builder()
                    .url("$rawUrl/auth/v1/recover")
                    .addHeader("apikey", rawPublishableKey)
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) Result.success(Unit)
                    else Result.failure(IllegalStateException("Recovery request failed (${response.code})."))
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Executes an idempotent PostgREST upsert for a queued low-risk operation (attendance / Qur'an log).
     * Never used to bypass RLS; runs strictly with the authenticated user's Bearer token.
     */
    suspend fun pushQueuedOperation(
        tableName: String,
        payloadJson: String,
        onConflictColumn: String = "operation_id"
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Supabase is awaiting configuration.")
            )
        }
        val token = currentAccessToken ?: return@withContext Result.failure(
            IllegalStateException("Supabase user session required to push changes under Row Level Security.")
        )
        val safeTable = tableName.trim().lowercase()
        val allowedTables = setOf(
            "attendance_records",
            "quran_reading_logs",
            "hifz_records",
            "murajaah_logs"
        )
        if (safeTable !in allowedTables) {
            return@withContext Result.failure(
                SecurityException("Offline queue sync is restricted to approved low-risk tables only.")
            )
        }
        try {
            val request = Request.Builder()
                .url("$rawUrl/rest/v1/$safeTable?on_conflict=$onConflictColumn")
                .addHeader("apikey", rawPublishableKey)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(payloadJson.toRequestBody(jsonMediaType))
                .build()
            httpClient.newCall(request).execute().use { response ->
                when {
                    response.isSuccessful -> Result.success(Unit)
                    response.code == 409 -> Result.failure(
                        SyncConflictException("Server has a newer record or duplicate key conflict (HTTP 409).")
                    )
                    else -> Result.failure(
                        IllegalStateException("Supabase PostgREST rejected sync (${response.code}).")
                    )
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Verifies PostgREST health / reachability when configured.
     */
    suspend fun pingHealth(): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(IllegalStateException("Supabase awaiting configuration"))
        }
        try {
            val request = Request.Builder()
                .url("$rawUrl/rest/v1/school_config?select=id,school_name&limit=1")
                .addHeader("apikey", rawPublishableKey)
                .apply {
                    currentAccessToken?.let { addHeader("Authorization", "Bearer $it") }
                }
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val count = runCatching { JSONArray(body).length() }.getOrDefault(0)
                    Result.success("Supabase reachable (HTTP ${response.code}, $count config row(s))")
                } else {
                    Result.failure(IllegalStateException("HTTP ${response.code} — ensure RLS & schema are deployed"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class SyncConflictException(message: String) : Exception(message)
