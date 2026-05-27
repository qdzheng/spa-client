package com.zane.fwknopclient.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.zane.fwknopclient.model.SpaProfile
import com.zane.fwknopclient.ui.theme.*
import com.zane.fwknopclient.ui.viewmodel.ProfileViewModel
import java.util.concurrent.Executors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrScanScreen(
    viewModel: ProfileViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Check & request camera permission
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted }
    )

    LaunchedEffect(key1 = true) {
        if (!hasCameraPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Scan Config QR", fontWeight = FontWeight.Bold, color = TextPrimaryDark) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back", tint = NeonCyan)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepSpaceBlack,
                    titleContentColor = TextPrimaryDark
                )
            )
        },
        containerColor = DeepSpaceBlack
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (hasCameraPermission) {
                val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
                var isScanningActive by remember { mutableStateOf(true) }

                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }

                        val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                        cameraProviderFuture.addListener({
                            val cameraProvider = cameraProviderFuture.get()

                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }

                            // ML Kit Barcode Analyzer setup
                            val options = BarcodeScannerOptions.Builder()
                                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                                .build()
                            val scanner = BarcodeScanning.getClient(options)

                            val imageAnalysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { analysis ->
                                    analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                        if (!isScanningActive) {
                                            imageProxy.close()
                                            return@setAnalyzer
                                        }

                                        val mediaImage = imageProxy.image
                                        if (mediaImage != null) {
                                            val image = InputImage.fromMediaImage(
                                                mediaImage,
                                                imageProxy.imageInfo.rotationDegrees
                                            )
                                            scanner.process(image)
                                                .addOnSuccessListener { barcodes ->
                                                    for (barcode in barcodes) {
                                                        val rawText = barcode.rawValue
                                                        if (!rawText.isNullOrBlank()) {
                                                            isScanningActive = false
                                                            triggerVibration(ctx)
                                                            parseAndSaveProfile(rawText, viewModel)
                                                            onNavigateBack()
                                                            break
                                                        }
                                                    }
                                                }
                                                .addOnFailureListener {
                                                    Log.e("QrScanScreen", "ML Kit processing failure", it)
                                                }
                                                .addOnCompleteListener {
                                                    imageProxy.close()
                                                }
                                        } else {
                                            imageProxy.close()
                                        }
                                    }
                                }

                            try {
                                cameraProvider.unbindAll()
                                cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageAnalysis
                                )
                            } catch (exc: Exception) {
                                Log.e("QrScanScreen", "Camera binding failed", exc)
                            }
                        }, ContextCompat.getMainExecutor(ctx))

                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Finder Overlays
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Scanner box
                        Box(
                            modifier = Modifier
                                .size(250.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(Color.Transparent)
                        ) {
                            // Border styling for QR finder box
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.White.copy(alpha = 0.05f))
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            text = "Point camera at an fwknop profile QR code.\nKeys and settings will automatically configure.",
                            color = TextSecondaryDark,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 32.dp),
                            lineHeight = 18.sp
                        )
                    }
                }

                DisposableEffect(Unit) {
                    onDispose {
                        cameraExecutor.shutdown()
                    }
                }

            } else {
                // Permission Denied View
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(DeepSpaceBlack)
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Camera Permission Required",
                        color = TextPrimaryDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "We need access to your camera to scan Single Packet Authorization config QR codes.",
                        color = TextSecondaryDark,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = { launcher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                    ) {
                        Text("Grant Permission", color = DeepSpaceBlack)
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun triggerVibration(context: Context) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator?.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            @Suppress("DEPRECATION")
            vibrator?.vibrate(100)
        }
    } catch (e: Exception) {
        // ignore if vibrator is absent
    }
}

private fun parseAndSaveProfile(text: String, viewModel: ProfileViewModel) {
    try {
        // Parse configurations from space-separated key-value tokens (e.g. KEY_BASE64:XYZ SERVER_IP:1.2.3.4)
        var name = "Imported Server"
        var serverIp = ""
        var serverPort = 62201
        var protocol = "UDP"
        var accessRequest = "0.0.0.0,tcp/22"
        var encryptionKey = ""
        var isKeyBase64 = false
        var hmacKey = ""
        var isHmacBase64 = false
        var timeout = 30
        var digestType = "SHA256"
        var hmacType = "SHA256"
        var sourceIpMode = "Resolve IP"
        var customSourceIp = ""
        var natAccess = ""
        var isNatLocal = false
        var serverCmd = ""
        var isLegacy = false

        // Splitting tokens by space. Handle spaces inside strings by basic parsing.
        val tokens = text.split(" ")
        for (token in tokens) {
            val parts = token.split(":", limit = 2)
            if (parts.size == 2) {
                val key = parts[0].uppercase()
                val value = parts[1]

                when (key) {
                    "NAME", "PROFILE_NAME" -> name = value.replace("_", " ")
                    "SERVER", "SERVER_IP", "IP" -> serverIp = value
                    "PORT", "SERVER_PORT" -> serverPort = value.toIntOrNull() ?: 62201
                    "PROTO", "PROTOCOL" -> protocol = value.uppercase()
                    "ACCESS", "PORTS" -> accessRequest = value
                    "KEY_BASE64" -> {
                        encryptionKey = value
                        isKeyBase64 = true
                    }
                    "KEY" -> {
                        encryptionKey = value
                        isKeyBase64 = false
                    }
                    "HMAC_KEY_BASE64" -> {
                        hmacKey = value
                        isHmacBase64 = true
                    }
                    "HMAC_KEY", "HMAC" -> {
                        hmacKey = value
                        isHmacBase64 = false
                    }
                    "TIMEOUT" -> timeout = value.toIntOrNull() ?: 30
                    "DIGEST", "DIGEST_TYPE" -> digestType = value.uppercase()
                    "HMAC_TYPE" -> hmacType = value.uppercase()
                    "SOURCE_IP_MODE" -> sourceIpMode = value
                    "CUSTOM_SOURCE_IP" -> customSourceIp = value
                    "NAT_ACCESS" -> natAccess = value
                    "NAT_LOCAL" -> isNatLocal = value.lowercase() == "true"
                    "CMD", "SERVER_CMD" -> serverCmd = value.replace("_", " ")
                    "LEGACY" -> isLegacy = value.lowercase() == "true"
                }
            }
        }

        if (serverIp.isNotBlank() && encryptionKey.isNotBlank()) {
            val profile = SpaProfile(
                name = name,
                serverIp = serverIp,
                serverPort = serverPort,
                protocol = protocol,
                accessRequest = accessRequest,
                encryptionKey = encryptionKey,
                isKeyBase64 = isKeyBase64,
                hmacKey = hmacKey,
                isHmacBase64 = isHmacBase64,
                timeout = timeout,
                digestType = digestType,
                hmacType = hmacType,
                sourceIpMode = sourceIpMode,
                customSourceIp = customSourceIp,
                natAccess = natAccess,
                isNatLocal = isNatLocal,
                serverCmd = serverCmd,
                isLegacy = isLegacy
            )
            viewModel.saveProfile(profile)
        }
    } catch (e: Exception) {
        Log.e("QrScanScreen", "Error parsing scanned QR configuration", e)
    }
}
