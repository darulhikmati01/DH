package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.SystemClock
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import android.media.ExifInterface
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.*
import java.io.File
import java.util.concurrent.Executors

/**
 * Prevents the Activity ON_STOP session-lock guard from wiping the user's current screen
 * while the zero-permission Android Photo Picker or permission sheet is momentarily displayed.
 */
object MediaLaunchGuard {
    @Volatile
    private var activeUntilElapsedMs: Long = 0L

    fun beginExternalPicker(graceWindowMs: Long = 180_000L) {
        activeUntilElapsedMs = SystemClock.elapsedRealtime() + graceWindowMs
    }

    fun endExternalPicker() {
        activeUntilElapsedMs = 0L
    }

    fun isExternalPickerActive(): Boolean {
        val until = activeUntilElapsedMs
        return until > 0L && SystemClock.elapsedRealtime() < until
    }
}

/**
 * Clean modal chooser offering **Choose Photos** (zero-permission Android Photo Picker)
 * and **Camera (In-App)** (CameraX live viewfinder inside DH 01 — never exits the app).
 */
@Composable
fun PhotoSourceChooserDialog(
    language: AppLanguage,
    onChoosePhotos: () -> Unit,
    onOpenInAppCamera: () -> Unit,
    onDismiss: () -> Unit
) {
    val title = when (language) {
        AppLanguage.HAUSA -> "Zaɓi Hanyar Ɗora Hoto"
        AppLanguage.ARABIC -> "اختر مصدر الصورة"
        AppLanguage.ENGLISH -> "Select Photo Source"
    }
    val photosLabel = when (language) {
        AppLanguage.HAUSA -> "Zaɓi Hoto (Gallery)"
        AppLanguage.ARABIC -> "اختيار من المعرض"
        AppLanguage.ENGLISH -> "Choose Photos"
    }
    val photosDesc = when (language) {
        AppLanguage.HAUSA -> "Buɗe hotuna daga na'urar ba tare da barin DH 01 ba."
        AppLanguage.ARABIC -> "اختر صورة محفوظة بدون إعادة تشغيل التطبيق."
        AppLanguage.ENGLISH -> "Pick from your device gallery without resetting the app."
    }
    val camLabel = when (language) {
        AppLanguage.HAUSA -> "Kyamara a Cikin App"
        AppLanguage.ARABIC -> "الكاميرا داخل التطبيق"
        AppLanguage.ENGLISH -> "Camera (In-App)"
    }
    val camDesc = when (language) {
        AppLanguage.HAUSA -> "Ɗauki hoto kai tsaye a cikin DH 01 kamar ChatGPT."
        AppLanguage.ARABIC -> "التقط صورة مباشرة داخل التطبيق دون مغادرته."
        AppLanguage.ENGLISH -> "Capture live inside DH 01 without exiting the screen."
    }
    val cancelLabel = when (language) {
        AppLanguage.HAUSA -> "Soke"
        AppLanguage.ARABIC -> "إلغاء"
        AppLanguage.ENGLISH -> "Cancel"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhite,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = EmeraldDeep,
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CreamBackground,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clickable {
                            onDismiss()
                            onChoosePhotos()
                        }
                        .testTag("chooser_pick_photos_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(GoldLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = EmeraldDeep)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(photosLabel, style = MaterialTheme.typography.titleSmall, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                            Text(photosDesc, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldDeep.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, EmeraldDeep.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clickable {
                            onDismiss()
                            onOpenInAppCamera()
                        }
                        .testTag("chooser_in_app_camera_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(EmeraldDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = GoldLight)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(camLabel, style = MaterialTheme.typography.titleSmall, color = EmeraldDeep, fontWeight = FontWeight.Bold)
                            Text(camDesc, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(cancelLabel, color = InkMuted)
            }
        }
    )
}

/**
 * Full-screen in-app CameraX capture modal (zero external camera intent).
 * Supports front/back camera switching, live preview, capture, retake, and use-photo.
 */
@Composable
fun InAppCameraModal(
    language: AppLanguage,
    preferFrontCamera: Boolean = true,
    onCaptured: (Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }
    var useFront by remember { mutableStateOf(preferFrontCamera) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val bgExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose { bgExecutor.shutdown() }
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        MediaLaunchGuard.endExternalPicker()
        hasPermission = granted
        permissionDenied = !granted
    }

    LaunchedEffect(hasPermission) {
        if (!hasPermission && !permissionDenied) {
            MediaLaunchGuard.beginExternalPicker(60_000L)
            permLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val camTitle = when (language) {
        AppLanguage.HAUSA -> "Kyamarar DH 01"
        AppLanguage.ARABIC -> "كاميرا DH 01"
        AppLanguage.ENGLISH -> "DH 01 Camera"
    }
    val retakeLbl = when (language) {
        AppLanguage.HAUSA -> "Sake Ɗauka"
        AppLanguage.ARABIC -> "إعادة الالتقاط"
        AppLanguage.ENGLISH -> "Retake"
    }
    val useLbl = when (language) {
        AppLanguage.HAUSA -> "Yi Amfani da Hoto"
        AppLanguage.ARABIC -> "استخدام الصورة"
        AppLanguage.ENGLISH -> "Use Photo"
    }
    val deniedLbl = when (language) {
        AppLanguage.HAUSA -> "An hana izinin kyamara. Da fatan za a zaɓi 'Choose Photos'."
        AppLanguage.ARABIC -> "تم رفض إذن الكاميرا. يمكنك استخدام خيار المعرض."
        AppLanguage.ENGLISH -> "Camera permission was denied. Please use Choose Photos instead."
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF071A12))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("in_app_camera_modal")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("camera_close_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close camera", tint = PureWhite)
                    }
                    Text(
                        text = camTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    if (capturedBitmap == null && hasPermission) {
                        IconButton(
                            onClick = { useFront = !useFront },
                            modifier = Modifier.testTag("camera_flip_btn")
                        ) {
                            Icon(Icons.Default.Cameraswitch, contentDescription = "Switch camera", tint = PureWhite)
                        }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }
                }

                // Viewfinder / Captured preview
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.Black)
                        .border(1.5.dp, GoldAccent.copy(alpha = 0.55f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = capturedBitmap
                    when {
                        bmp != null -> {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Captured photo preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        !hasPermission -> {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, tint = GoldLight, modifier = Modifier.size(48.dp))
                                Text(
                                    text = deniedLbl,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PureWhite,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = {
                                        MediaLaunchGuard.beginExternalPicker(60_000L)
                                        permLauncher.launch(Manifest.permission.CAMERA)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = EmeraldDeep),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Retry Permission", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        else -> {
                            CameraXPreviewBox(
                                useFront = useFront,
                                imageCapture = imageCapture,
                                lifecycleOwner = lifecycleOwner,
                                onError = { msg -> errorText = msg }
                            )
                        }
                    }

                    if (!errorText.isNullOrBlank()) {
                        Surface(
                            color = DangerRed.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp)
                        ) {
                            Text(
                                text = errorText.orEmpty(),
                                color = PureWhite,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Bottom controls (Shutter OR Retake / Use Photo)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 22.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = capturedBitmap
                    if (bmp != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    capturedBitmap = null
                                    errorText = null
                                },
                                border = BorderStroke(1.5.dp, PureWhite.copy(alpha = 0.8f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("camera_retake_btn")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = PureWhite)
                                Spacer(Modifier.width(6.dp))
                                Text(retakeLbl, color = PureWhite, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { onCaptured(bmp) },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = EmeraldDeep),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("camera_use_photo_btn")
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(useLbl, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .border(4.dp, GoldLight, CircleShape)
                                .padding(6.dp)
                                .clip(CircleShape)
                                .background(if (isCapturing || !hasPermission) Color.Gray else PureWhite)
                                .clickable(enabled = hasPermission && !isCapturing) {
                                    isCapturing = true
                                    errorText = null
                                    val tempFile = File.createTempFile("dh01_cam_", ".jpg", context.cacheDir)
                                    val output = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                                    imageCapture.takePicture(
                                        output,
                                        bgExecutor,
                                        object : ImageCapture.OnImageSavedCallback {
                                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                                val decoded = decodeRotatedCameraFile(tempFile, useFront)
                                                runCatching { tempFile.delete() }
                                                mainExecutor.execute {
                                                    isCapturing = false
                                                    if (decoded != null) {
                                                        capturedBitmap = decoded
                                                    } else {
                                                        errorText = "Failed to process captured photo."
                                                    }
                                                }
                                            }

                                            override fun onError(exception: ImageCaptureException) {
                                                runCatching { tempFile.delete() }
                                                mainExecutor.execute {
                                                    isCapturing = false
                                                    errorText = exception.message ?: "Camera capture failed."
                                                }
                                            }
                                        }
                                    )
                                }
                                .testTag("camera_shutter_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCapturing) {
                                CircularProgressIndicator(color = EmeraldDeep, strokeWidth = 3.dp, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraXPreviewBox(
    useFront: Boolean,
    imageCapture: ImageCapture,
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val previewView = remember(context) {
        PreviewView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    LaunchedEffect(useFront, lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            runCatching {
                val cameraProvider = providerFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val lens = if (useFront) CameraSelector.LENS_FACING_FRONT else CameraSelector.LENS_FACING_BACK
                val selector = CameraSelector.Builder().requireLensFacing(lens).build()
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
            }.onFailure { err ->
                // Fallback to any available camera
                runCatching {
                    val cameraProvider = providerFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageCapture)
                }.onFailure { fallbackErr ->
                    onError(fallbackErr.message ?: err.message ?: "Camera unavailable on this device.")
                }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}

private fun decodeRotatedCameraFile(file: File, mirrorHorizontal: Boolean): Bitmap? = runCatching {
    val raw = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
    val rotation = runCatching {
        when (ExifInterface(file.absolutePath).getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        )) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    }.getOrDefault(0f)
    val matrix = Matrix().apply {
        if (rotation != 0f) postRotate(rotation)
        if (mirrorHorizontal) postScale(-1f, 1f)
    }
    val oriented = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    val maxDim = 960
    if (oriented.width > maxDim || oriented.height > maxDim) {
        val scale = minOf(maxDim.toFloat() / oriented.width, maxDim.toFloat() / oriented.height)
        Bitmap.createScaledBitmap(
            oriented,
            (oriented.width * scale).toInt().coerceAtLeast(1),
            (oriented.height * scale).toInt().coerceAtLeast(1),
            true
        )
    } else oriented
}.getOrNull()
