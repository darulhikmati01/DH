package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.UserAccountEntity
import com.example.data.repository.AvatarBitmapEncoder
import com.example.data.repository.UserAvatarCodec
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Reusable circular avatar displaying the user's saved photo (decoded from base64 data URL)
 * or falling back to crisp initials when none is cached yet.
 */
@Composable
fun UserAvatarCircle(
    avatarDataUrl: String?,
    fullName: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(avatarDataUrl) {
        if (UserAvatarCodec.isValidAvatarValue(avatarDataUrl)) {
            AvatarBitmapEncoder.decodeDataUrlToBitmap(avatarDataUrl)
        } else null
    }
    val initials = remember(fullName) {
        fullName
            .trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifBlank { "DH" }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(GoldLight)
            .border(1.5.dp, GoldAccent, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "$fullName profile photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = EmeraldDeep,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

private fun decodePickedBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val src = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
            val maxDim = 960
            val w = info.size.width
            val h = info.size.height
            if (w > maxDim || h > maxDim) {
                val scale = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
                decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
    }
}.getOrNull()

/**
 * Full-screen mandatory gate blocking access to all DH 01 screens until the active user
 * (including the Owner @Darul Hikam 01) captures or uploads a cropped profile photo.
 */
@Composable
fun MandatoryProfilePhotoGate(
    user: UserAccountEntity,
    language: AppLanguage,
    onSavePhoto: (dataUrl: String, onDone: (Result<String>) -> Unit) -> Unit,
    onSignOut: () -> Unit,
    existingAvatarUrl: String = "",
    allowCancel: Boolean = false,
    onCancel: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var previewDataUrl by remember(existingAvatarUrl) { mutableStateOf(existingAvatarUrl) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val previewBitmap by produceState<Bitmap?>(initialValue = null, sourceBitmap, zoom, panX, panY) {
        val src = sourceBitmap
        if (src != null) {
            value = withContext(Dispatchers.Default) {
                val encoded = AvatarBitmapEncoder.cropZoomAndEncodeJpegDataUrl(
                    source = src,
                    zoom = zoom,
                    panX = panX,
                    panY = panY,
                    targetSize = 256
                )
                previewDataUrl = encoded
                AvatarBitmapEncoder.decodeDataUrlToBitmap(encoded)
            }
        } else if (UserAvatarCodec.isValidAvatarValue(previewDataUrl)) {
            value = withContext(Dispatchers.Default) {
                AvatarBitmapEncoder.decodeDataUrlToBitmap(previewDataUrl)
            }
        } else {
            value = null
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            sourceBitmap = bmp
            zoom = 1f
            panX = 0f
            panY = 0f
            validationError = null
        } else {
            validationError = when (language) {
                AppLanguage.HAUSA -> "Ba a ɗauki hoto ba. Sake gwadawa ko ka zaɓa daga gallery."
                AppLanguage.ARABIC -> "لم يتم التقاط صورة. حاول مرة أخرى أو اختر من المعرض."
                AppLanguage.ENGLISH -> "No photo was captured. Please try again or pick from gallery."
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraLauncher.launch(null)
        } else {
            validationError = when (language) {
                AppLanguage.HAUSA -> "An hana izinin kyamara. Zaka iya zaɓar hoto daga gallery."
                AppLanguage.ARABIC -> "تم رفض إذن الكاميرا. يمكنك اختيار صورة من المعرض."
                AppLanguage.ENGLISH -> "Camera permission denied. Please choose an image from your gallery."
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { decodePickedBitmap(context, uri) }
                if (bmp != null) {
                    sourceBitmap = bmp
                    zoom = 1f
                    panX = 0f
                    panY = 0f
                    validationError = null
                } else {
                    validationError = when (language) {
                        AppLanguage.HAUSA -> "Ba a iya buɗe hoton da aka zaɓa ba."
                        AppLanguage.ARABIC -> "تعذر قراءة الصورة المختارة."
                        AppLanguage.ENGLISH -> "Could not load the selected image."
                    }
                }
            }
        }
    }

    val titleText = when (language) {
        AppLanguage.HAUSA -> "Sanya Hoton Profile (Wajibi)"
        AppLanguage.ARABIC -> "رفع صورة الملف الشخصي (إلزامي)"
        AppLanguage.ENGLISH -> "Upload Profile Photo (Required)"
    }
    val subtitleText = when (language) {
        AppLanguage.HAUSA -> "Kowane asusu a DH 01 — ciki har da Owner (@Darul Hikam 01) — dole ne ya kasance yana da hoton profile kafin shiga."
        AppLanguage.ARABIC -> "يُشترط لكل حساب في DH 01 — بما في ذلك المالك (@Darul Hikam 01) — وجود صورة شخصية واضحة قبل الدخول."
        AppLanguage.ENGLISH -> "Every DH 01 account — including the Owner (@Darul Hikam 01) — must have a verified profile photo before accessing the app."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(EmeraldDeep, CreamBackground, CreamBackground)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("mandatory_photo_gate")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = GoldAccent.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, GoldLight)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Security, contentDescription = null, tint = GoldLight, modifier = Modifier.size(16.dp))
                    Text(
                        text = "DH 01 • @Darul Hikam 01",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${user.fullName} • ${user.schoolIdNo.ifBlank { user.email }}",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldDark,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        textAlign = TextAlign.Center
                    )

                    // Live circular crop preview
                    Box(
                        modifier = Modifier
                            .size(172.dp)
                            .clip(CircleShape)
                            .background(CreamBackground)
                            .border(3.dp, if (previewBitmap != null) EmeraldDeep else BorderWarm, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Cropped profile photo preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "No profile photo selected",
                                    tint = EmeraldDeep.copy(alpha = 0.5f),
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = when (language) {
                                        AppLanguage.HAUSA -> "Babu Hoto"
                                        AppLanguage.ARABIC -> "لا توجد صورة"
                                        AppLanguage.ENGLISH -> "No Photo Yet"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkMuted
                                )
                            }
                        }
                    }

                    // Camera & Photo Picker buttons (zero broad storage permissions!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    cameraLauncher.launch(null)
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            },
                            border = BorderStroke(1.dp, EmeraldDeep),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("photo_camera_btn")
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when (language) {
                                    AppLanguage.HAUSA -> "Kyamara"
                                    AppLanguage.ARABIC -> "الكاميرا"
                                    AppLanguage.ENGLISH -> "Camera"
                                },
                                color = EmeraldDeep
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, GoldDark),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("photo_upload_btn")
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = GoldDark, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = when (language) {
                                    AppLanguage.HAUSA -> "Zaɓi Hoto"
                                    AppLanguage.ARABIC -> "اختيار صورة"
                                    AppLanguage.ENGLISH -> "Upload"
                                },
                                color = InkPrimary
                            )
                        }
                    }

                    // Crop & Zoom Controls when a new photo is loaded
                    if (sourceBitmap != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CreamBackground,
                            border = BorderStroke(1.dp, BorderWarm),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = when (language) {
                                        AppLanguage.HAUSA -> "Daidaita da Yanke Hoto (Crop & Zoom)"
                                        AppLanguage.ARABIC -> "قص وتكبير الصورة"
                                        AppLanguage.ENGLISH -> "Crop & Zoom Framing"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldDeep,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("Zoom: ${String.format("%.1fx", zoom)}", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                Slider(
                                    value = zoom,
                                    onValueChange = { zoom = it },
                                    valueRange = 1f..3f,
                                    modifier = Modifier.testTag("photo_zoom_slider")
                                )
                                Text("Horizontal Position", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                Slider(
                                    value = panX,
                                    onValueChange = { panX = it },
                                    valueRange = -1f..1f,
                                    modifier = Modifier.testTag("photo_pan_x_slider")
                                )
                                Text("Vertical Position", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                Slider(
                                    value = panY,
                                    onValueChange = { panY = it },
                                    valueRange = -1f..1f,
                                    modifier = Modifier.testTag("photo_pan_y_slider")
                                )
                            }
                        }
                    }

                    if (!validationError.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DangerRed.copy(alpha = 0.1f),
                            border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("photo_validation_error")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                                Text(
                                    text = validationError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DangerRed,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            val src = sourceBitmap
                            val finalUrl = if (src != null) {
                                AvatarBitmapEncoder.cropZoomAndEncodeJpegDataUrl(
                                    source = src,
                                    zoom = zoom,
                                    panX = panX,
                                    panY = panY,
                                    targetSize = 256
                                )
                            } else {
                                previewDataUrl
                            }
                            if (!UserAvatarCodec.isValidAvatarValue(finalUrl)) {
                                validationError = when (language) {
                                    AppLanguage.HAUSA -> "Dole ne ka ɗauki ko ka zaɓi hoton profile kafin shiga DH 01."
                                    AppLanguage.ARABIC -> "يجب التقاط صورة شخصية أو اختيارها قبل الدخول إلى DH 01."
                                    AppLanguage.ENGLISH -> "Profile photo is required. Please capture or upload a photo before entering DH 01."
                                }
                                return@Button
                            }
                            isSaving = true
                            validationError = null
                            onSavePhoto(finalUrl) { res ->
                                isSaving = false
                                if (res.isFailure) {
                                    validationError = res.exceptionOrNull()?.message
                                        ?: "Failed to save profile photo."
                                }
                            }
                        },
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep, contentColor = PureWhite),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("photo_save_continue_btn")
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = PureWhite,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.HAUSA -> "Ajiye Hoto & Shiga DH 01"
                                AppLanguage.ARABIC -> "حفظ الصورة والدخول إلى DH 01"
                                AppLanguage.ENGLISH -> "Save Photo & Enter DH 01"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (allowCancel) {
                            TextButton(
                                onClick = onCancel,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Cancel", color = InkMuted)
                            }
                        } else {
                            Spacer(Modifier.width(1.dp))
                        }
                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("photo_gate_sign_out_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when (language) {
                                    AppLanguage.HAUSA -> "Fita"
                                    AppLanguage.ARABIC -> "خروج"
                                    AppLanguage.ENGLISH -> "Sign Out"
                                },
                                color = DangerRed
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact inline mandatory photo picker for Registration dialogs & Profile Edit forms.
 * Supports camera capture and zero-permission Photo Picker with preview validation.
 */
@Composable
fun InlineMandatoryPhotoPicker(
    avatarDataUrl: String,
    fullName: String,
    onAvatarEncoded: (String) -> Unit,
    language: AppLanguage,
    errorText: String? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var localErr by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            scope.launch {
                val url = withContext(Dispatchers.Default) {
                    AvatarBitmapEncoder.cropZoomAndEncodeJpegDataUrl(bmp, targetSize = 256)
                }
                localErr = null
                onAvatarEncoded(url)
            }
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) cameraLauncher.launch(null)
        else localErr = "Camera permission denied. Use Upload instead."
    }
    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { decodePickedBitmap(context, uri) }
                if (bmp != null) {
                    val url = withContext(Dispatchers.Default) {
                        AvatarBitmapEncoder.cropZoomAndEncodeJpegDataUrl(bmp, targetSize = 256)
                    }
                    localErr = null
                    onAvatarEncoded(url)
                } else {
                    localErr = "Could not load selected image."
                }
            }
        }
    }

    val shownError = errorText?.takeIf { it.isNotBlank() } ?: localErr
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CreamBackground,
        border = BorderStroke(
            1.dp,
            if (!shownError.isNullOrBlank()) DangerRed else if (UserAvatarCodec.isValidAvatarValue(avatarDataUrl)) EmeraldDeep else BorderWarm
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UserAvatarCircle(
                    avatarDataUrl = avatarDataUrl,
                    fullName = fullName,
                    size = 56.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (language) {
                            AppLanguage.HAUSA -> "Hoton Profile (Wajibi) *"
                            AppLanguage.ARABIC -> "صورة الملف الشخصي (إلزامي) *"
                            AppLanguage.ENGLISH -> "Profile Photo (Required) *"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (UserAvatarCodec.isValidAvatarValue(avatarDataUrl)) {
                            "Photo ready ✓"
                        } else {
                            "Required before saving account."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (UserAvatarCodec.isValidAvatarValue(avatarDataUrl)) EmeraldDeep else DangerRed
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        val ok = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED
                        if (ok) cameraLauncher.launch(null)
                        else permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("inline_photo_camera_btn")
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Camera")
                }
                OutlinedButton(
                    onClick = {
                        pickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("inline_photo_upload_btn")
                ) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Upload")
                }
            }
            if (!shownError.isNullOrBlank()) {
                Text(
                    text = shownError,
                    style = MaterialTheme.typography.labelSmall,
                    color = DangerRed
                )
            }
        }
    }
}
