package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pipeline.PipelineProgress
import com.example.pipeline.PipelineStage
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ProcessingScreen(
    progress: PipelineProgress
) {
    val stages = listOf(
        PipelineStage.FILE_VALIDATION,
        PipelineStage.QUALITY_ANALYSIS,
        PipelineStage.CLASSIFICATION,
        PipelineStage.OCR_EXTRACTION,
        PipelineStage.LAYOUT_ANALYSIS,
        PipelineStage.TAMPER_FORENSICS,
        PipelineStage.BIOMETRICS_CHECK,
        PipelineStage.CONSISTENCY_CHECK,
        PipelineStage.RISK_ENGINE,
        PipelineStage.AI_ORCHESTRATION
    )

    val animatedFraction by animateFloatAsState(
        targetValue = progress.progressFraction,
        label = "pipeline_progress"
    )

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            ReferenceDisplayHeadline(
                regularPrefix = "Analyzing\n",
                italicAccent = "forensic markers",
                regularSuffix = "..."
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = progress.statusMessage,
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Glowing Arc Stadium Progress Bar
            LinearProgressIndicator(
                progress = { animatedFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .testTag("pipeline_progress_bar"),
                color = EmeraldLight,
                trackColor = Color.White.copy(alpha = 0.15f)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Stage execution card in Frosted Surface
            Surface(
                color = FrostedCardSurface,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(1.dp, FrostedCardOutline, RoundedCornerShape(28.dp))
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(stages) { stage ->
                        val isCompleted = progress.currentStage.stepNumber > stage.stepNumber || progress.currentStage == PipelineStage.COMPLETED
                        val isCurrent = progress.currentStage == stage

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isCurrent) Color.White.copy(alpha = 0.12f) else Color.Transparent
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isCompleted -> VibrantEmeraldBadge
                                            isCurrent -> VibrantIndigoBadge
                                            else -> Color.White.copy(alpha = 0.12f)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCompleted) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else if (isCurrent) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Text(
                                        text = "${stage.stepNumber}",
                                        fontSize = 11.sp,
                                        color = TextMuted,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column {
                                Text(
                                    text = stage.title,
                                    fontSize = 13.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCurrent) Color.White else if (isCompleted) EmeraldLight else TextMuted
                                )
                                if (isCurrent) {
                                    Text(
                                        text = "Executing deterministic check...",
                                        fontSize = 11.sp,
                                        color = CyanAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
