package com.example.ui.screens

import android.graphics.Bitmap
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay

enum class LivenessStep(val prompt: String, val instruction: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    LOOK_STRAIGHT("Position Face", "Center your face in the oval frame", Icons.Default.Face),
    BLINK("Blink Eyes", "Blink both eyes naturally to confirm live presence", Icons.Default.Visibility),
    TURN_LEFT("Turn Left", "Slowly turn your head slightly to the left", Icons.Default.ArrowBack),
    TURN_RIGHT("Turn Right", "Now turn your head slightly to the right", Icons.Default.ArrowForward),
    CAPTURED("Live Face Verified", "Full 3D facial geometry captured successfully", Icons.Default.CheckCircle)
}

@Composable
fun SelfieScreen(
    documentBitmap: Bitmap,
    onBack: () -> Unit,
    onProceedWithSelfie: (Bitmap?) -> Unit
) {
    var selfieBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var currentStep by remember { mutableStateOf(LivenessStep.LOOK_STRAIGHT) }
    var stepCompletedCount by remember { mutableIntStateOf(0) }
    var isLiveInteractiveActive by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        isLiveInteractiveActive = granted
    }

    // Pulsing guide animation for interactive liveness
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_liveness")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp: Bitmap? ->
        if (bmp != null) {
            selfieBitmap = bmp
            currentStep = LivenessStep.CAPTURED
            stepCompletedCount = 4
            isLiveInteractiveActive = false
        }
    }

    // Auto-advance simulated/interactive challenge if user taps Start Liveness Sequence
    LaunchedEffect(isLiveInteractiveActive, currentStep) {
        if (false && isLiveInteractiveActive && currentStep != LivenessStep.CAPTURED) {
            delay(1800)
            when (currentStep) {
                LivenessStep.LOOK_STRAIGHT -> {
                    stepCompletedCount = 1
                    currentStep = LivenessStep.BLINK
                }
                LivenessStep.BLINK -> {
                    stepCompletedCount = 2
                    currentStep = LivenessStep.TURN_LEFT
                }
                LivenessStep.TURN_LEFT -> {
                    stepCompletedCount = 3
                    currentStep = LivenessStep.TURN_RIGHT
                }
                LivenessStep.TURN_RIGHT -> {
                    stepCompletedCount = 4
                    // Open camera to finalize capture
                    cameraLauncher.launch(null)
                }
                LivenessStep.CAPTURED -> {}
            }
        }
    }

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Biometrics & Liveness",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Active multi-angle face landmarker & portrait match",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ReferenceDisplayHeadline(
                    regularPrefix = "Confirm you're\n",
                    italicAccent = "really you",
                    regularSuffix = "."
                )

                Text(
                    text = "Live active 3D motion ensures physical human presence. Your live face is matched directly with the portrait in your document.",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )

                // Oval Glowing Viewport Frame
                Box(
                    modifier = Modifier
                        .scale(if (isLiveInteractiveActive) pulseScale else 1.0f)
                        .size(200.dp, 240.dp)
                        .shadow(
                            elevation = 20.dp,
                            shape = RoundedCornerShape(100.dp),
                            spotColor = if (selfieBitmap != null) EmeraldLight else AuraMagentaPink
                        )
                        .clip(RoundedCornerShape(100.dp))
                        .background(FrostedCardSurface)
                        .border(
                            width = 3.dp,
                            brush = Brush.linearGradient(
                                if (selfieBitmap != null) {
                                    listOf(EmeraldLight, Color.White, EmeraldPrimary)
                                } else if (isLiveInteractiveActive) {
                                    listOf(CyanAccent, Color.White, AuraElectricBlue)
                                } else {
                                    listOf(AuraMagentaPink, Color.White, AuraElectricBlue)
                                }
                            ),
                            shape = RoundedCornerShape(100.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selfieBitmap != null) {
                        Image(
                            bitmap = selfieBitmap!!.asImageBitmap(),
                            contentDescription = "Selfie Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (isLiveInteractiveActive) {
                        LivenessCamera(
                            modifier = Modifier.fillMaxSize(),
                            onStep = { completed ->
                                stepCompletedCount = completed
                                currentStep = when (completed) {
                                    1 -> LivenessStep.BLINK
                                    2 -> LivenessStep.TURN_LEFT
                                    3 -> LivenessStep.TURN_RIGHT
                                    else -> LivenessStep.CAPTURED
                                }
                            },
                            onComplete = { bitmap ->
                                selfieBitmap = bitmap
                                currentStep = LivenessStep.CAPTURED
                                stepCompletedCount = 4
                                isLiveInteractiveActive = false
                            }
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = currentStep.icon,
                                    contentDescription = null,
                                    tint = if (isLiveInteractiveActive) CyanAccent else Color.White,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = currentStep.prompt,
                                fontSize = 14.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = currentStep.instruction,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.8f),
                                textAlign = TextAlign.Center,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                // Interactive 4-Stage Liveness Step Indicator
                Surface(
                    color = FrostedCardSurface,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, FrostedCardOutline, RoundedCornerShape(22.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Liveness Actions",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                            Text(
                                text = "${minOf(stepCompletedCount, 4)} / 4 Completed",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (stepCompletedCount >= 4) EmeraldLight else CyanAccent
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val steps = listOf("Center", "Blink", "Turn Left", "Turn Right")
                            steps.forEachIndexed { index, name ->
                                val isDone = stepCompletedCount > index
                                val isCurrent = stepCompletedCount == index && isLiveInteractiveActive
                                Surface(
                                    color = when {
                                        isDone -> VibrantEmeraldBadge
                                        isCurrent -> VibrantIndigoBadge
                                        else -> Color.White.copy(alpha = 0.12f)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = name,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Interactive sequence initiation or direct capture
                if (selfieBitmap == null && !isLiveInteractiveActive) {
                    ReferenceActionButton(
                        text = "Start Liveness Check (Blink & Head Turn)",
                        leadingIcon = Icons.Default.PlayArrow,
                        onClick = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                isLiveInteractiveActive = true
                            } else {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                            currentStep = LivenessStep.LOOK_STRAIGHT
                            stepCompletedCount = 0
                        },
                        modifier = Modifier.testTag("start_liveness_sequence_button")
                    )

                    OutlinedButton(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("direct_capture_selfie_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Capture Selfie Directly", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else if (isLiveInteractiveActive && selfieBitmap == null) {
                    ReferenceActionButton(
                        text = "Camera Active — Snap Portrait",
                        leadingIcon = Icons.Default.CameraAlt,
                        onClick = { /* The in-app camera captures automatically after the final action. */ },
                        modifier = Modifier.testTag("capture_after_liveness_button")
                    )
                } else {
                    ReferenceActionButton(
                        text = "Retake Live Selfie",
                        leadingIcon = Icons.Default.Refresh,
                        onClick = {
                            selfieBitmap = null
                            isLiveInteractiveActive = false
                            currentStep = LivenessStep.LOOK_STRAIGHT
                            stepCompletedCount = 0
                        },
                        modifier = Modifier.testTag("retake_selfie_button")
                    )
                }

                // Continue to Full Pipeline
                ReferenceActionButton(
                    text = "Launch Full Verification Pipeline",
                    leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                    enabled = selfieBitmap != null,
                    onClick = { onProceedWithSelfie(selfieBitmap) },
                    modifier = Modifier.testTag("verify_with_selfie_button")
                )

                // Skip Option for Pure Document Inspection
                TextButton(
                    onClick = { onProceedWithSelfie(null) },
                    modifier = Modifier.testTag("skip_selfie_button")
                ) {
                    Text(
                        text = "Skip Face Matching (Inspect Document Only)",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.8f),
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
