package com.example.ui.components

import android.graphics.Bitmap
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors
import kotlin.math.abs

@Composable
fun LivenessCamera(modifier: Modifier = Modifier, onStep: (Int) -> Unit, onComplete: (Bitmap) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val executor = remember { Executors.newSingleThreadExecutor() }
    val detector = remember {
        FaceDetection.getClient(FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .build())
    }
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            val provider = providerFuture.get()
            val preview = Preview.Builder().build().also { it.surfaceProvider = previewView.surfaceProvider }
            var step = 0
            var eyesWereOpen = false
            val analysis = ImageAnalysis.Builder().setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST).build()
            analysis.setAnalyzer(executor) { imageProxy ->
                val image = imageProxy.image ?: return@setAnalyzer imageProxy.close()
                detector.process(InputImage.fromMediaImage(image, imageProxy.imageInfo.rotationDegrees))
                    .addOnSuccessListener { faces ->
                        val face = faces.firstOrNull() ?: return@addOnSuccessListener
                        val left = face.leftEyeOpenProbability ?: 1f
                        val right = face.rightEyeOpenProbability ?: 1f
                        val yaw = face.headEulerAngleY
                        when (step) {
                            0 -> if (abs(yaw) < 12f) { step = 1; onStep(step) }
                            1 -> { if (left > .65f && right > .65f) eyesWereOpen = true; if (eyesWereOpen && left < .25f && right < .25f) { step = 2; onStep(step) } }
                            2 -> if (yaw > 18f) { step = 3; onStep(step) }
                            3 -> if (yaw < -18f) { step = 4; onStep(step); previewView.bitmap?.let(onComplete) }
                        }
                    }.addOnCompleteListener { imageProxy.close() }
            }
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_FRONT_CAMERA, preview, analysis)
        }, ContextCompat.getMainExecutor(context))
        onDispose { detector.close(); executor.shutdown(); providerFuture.get().unbindAll() }
    }
    AndroidView(factory = { previewView }, modifier = modifier)
}
