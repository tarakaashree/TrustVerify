package com.example.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pipeline.QualityAnalyzer
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun QualityFeedbackScreen(
    bitmap: Bitmap,
    onBack: () -> Unit,
    onRecapture: () -> Unit,
    onContinuePipeline: () -> Unit
) {
    val analyzer = remember { QualityAnalyzer() }
    val qualityResult = remember(bitmap) { analyzer.analyzeBitmap(bitmap) }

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
                        text = "Quality Diagnostics",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Deterministic optics & forensic readability",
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
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Document Visualizer Dock
                Surface(
                    color = FrostedCardSurface,
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FrostedCardOutline, RoundedCornerShape(26.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = "Document Thumbnail",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Overall Score Pill Card
                ReferencePillCard(
                    title = "Quality Index: ${(qualityResult.overallQualityScore * 100).toInt()}%",
                    subtitle = if (qualityResult.needsRecapture) "Recapture recommended for highest OCR precision" else "Crisp optics — Ready for agentic pipeline",
                    icon = if (qualityResult.needsRecapture) Icons.Default.Warning else Icons.Default.CheckCircle,
                    iconBgColor = if (qualityResult.needsRecapture) VibrantAmberBadge else VibrantEmeraldBadge,
                    trailingBadge = {
                        Surface(
                            color = if (qualityResult.overallQualityScore >= 0.70f) Color(0xFFD1FAE5) else Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "${(qualityResult.overallQualityScore * 100).toInt()}%",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (qualityResult.overallQualityScore >= 0.70f) Color(0xFF065F46) else Color(0xFF92400E),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                )

                // Detailed Diagnostics Metrics in Frosted Stadium Card
                Surface(
                    color = FrostedCardSurface,
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FrostedCardOutline, RoundedCornerShape(26.dp))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Telemetry Diagnostics",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        MetricProgressBar(
                            label = "Sharpness & Focus (Laplacian)",
                            score = qualityResult.blurScore,
                            statusText = if (qualityResult.isBlurry) "Blurry" else "Crisp",
                            isPassing = !qualityResult.isBlurry
                        )

                        MetricProgressBar(
                            label = "Specular Glare Ratio",
                            score = 1.0f - (qualityResult.glareRatio * 15f),
                            statusText = if (qualityResult.hasGlare) "Glare Detected" else "Clear",
                            isPassing = !qualityResult.hasGlare
                        )

                        MetricProgressBar(
                            label = "Lighting & Exposure",
                            score = if (qualityResult.isDark || qualityResult.isOverexposed) 0.35f else 0.90f,
                            statusText = when {
                                qualityResult.isDark -> "Too Dark"
                                qualityResult.isOverexposed -> "Overexposed"
                                else -> "Optimal"
                            },
                            isPassing = !qualityResult.isDark && !qualityResult.isOverexposed
                        )

                        MetricProgressBar(
                            label = "Card Framing & Margins",
                            score = if (qualityResult.isCropped) 0.40f else 0.95f,
                            statusText = if (qualityResult.isCropped) "Edges Clipped" else "Fully Framed",
                            isPassing = !qualityResult.isCropped
                        )
                    }
                }

                // Actionable Feedback
                if (qualityResult.feedbackReasons.isNotEmpty()) {
                    ReferencePillCard(
                        title = "Capture Guidance",
                        subtitle = qualityResult.feedbackReasons.firstOrNull() ?: "Adjust lighting and re-angle camera",
                        icon = Icons.Default.Lightbulb,
                        iconBgColor = VibrantCoralBadge
                    )
                }

                // Action Buttons
                if (qualityResult.needsRecapture) {
                    ReferenceActionButton(
                        text = "Recapture Document",
                        leadingIcon = Icons.Default.Refresh,
                        onClick = onRecapture,
                        modifier = Modifier.testTag("recapture_button")
                    )

                    OutlinedButton(
                        onClick = onContinuePipeline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("proceed_anyway_button"),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = ButtonDefaults.outlinedButtonBorder(enabled = true)
                    ) {
                        Text("Proceed Anyway (Evaluate Step-Up Risk)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    ReferenceActionButton(
                        text = "Quality Approved — Continue",
                        leadingIcon = Icons.Default.Check,
                        onClick = onContinuePipeline,
                        modifier = Modifier.testTag("continue_pipeline_button")
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
