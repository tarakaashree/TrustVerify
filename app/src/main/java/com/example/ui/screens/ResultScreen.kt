package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pipeline.FullVerificationResult
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun ResultScreen(
    result: FullVerificationResult,
    onDone: () -> Unit
) {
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
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = EmeraldLight)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Verification Report",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Multi-engine deterministic forensics & signal evidence",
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
                // Outcome Header Stadium Card
                Surface(
                    color = FrostedCardSurface,
                    shape = RoundedCornerShape(28.dp),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FrostedCardOutline, RoundedCornerShape(28.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        StatusBadge(outcome = result.outcome)

                        Spacer(modifier = Modifier.height(18.dp))

                        TrustScoreGauge(score = result.trustScore)

                        Spacer(modifier = Modifier.height(14.dp))

                        RiskLevelChip(riskLevel = result.riskLevel)

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = result.deterministicEval.primaryReason,
                            fontSize = 14.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium
                        )

                        if (result.isSample) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = Color.Red.copy(alpha = 0.25f),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.border(1.dp, Color.Red.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            ) {
                                Text(
                                    text = "★ FICTIONAL COLLEGE TEST SAMPLE — NOT A REAL ID ★",
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                // Reference Pill Card: Direct Government Disclaimer
                ReferencePillCard(
                    title = "Autonomous Forensic Inspection",
                    subtitle = "Autonomous biometric forensics only; never implies official government verification",
                    icon = Icons.Default.AccountBalance,
                    iconBgColor = VibrantIndigoBadge
                )

                // Agentic AI Assessment in signature Frosted Glass
                Surface(
                    color = FrostedCardSurface,
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FrostedCardOutline, RoundedCornerShape(26.dp))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Agentic AI Assessment",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                            }

                            Surface(
                                color = Color.White.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = result.agenticExplanation.modelUsed,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = result.agenticExplanation.explanationText,
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.9f),
                            lineHeight = 19.sp
                        )
                    }
                }

                // Masked Fields
                Surface(
                    color = FrostedCardSurface,
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FrostedCardOutline, RoundedCornerShape(26.dp))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Extracted Identity Fields (Privacy Masked)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        result.ocr.fullName?.let {
                            MaskedFieldRow(label = "Full Name", value = it.maskedValue, confidence = it.confidence, icon = Icons.Default.Person)
                        }
                        result.ocr.documentNumber?.let {
                            MaskedFieldRow(label = "Document ID", value = it.maskedValue, confidence = it.confidence, icon = Icons.Default.Badge)
                        }
                        result.ocr.dateOfBirth?.let {
                            MaskedFieldRow(label = "Date of Birth", value = it.maskedValue, confidence = it.confidence, icon = Icons.Default.Cake)
                        }
                        result.ocr.expiryDate?.let {
                            MaskedFieldRow(label = "Expiration Date", value = it.maskedValue, confidence = it.confidence, icon = Icons.Default.Event)
                        }
                        result.ocr.nationality?.let {
                            MaskedFieldRow(label = "Nationality", value = it.maskedValue, confidence = it.confidence, icon = Icons.Default.Public)
                        }
                    }
                }

                // Evidence Reasons & Tamper Indicators
                Surface(
                    color = FrostedCardSurface,
                    shape = RoundedCornerShape(26.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FrostedCardOutline, RoundedCornerShape(26.dp))
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Forensics & Signal Evidence",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        result.deterministicEval.evidenceReasons.forEach { reason ->
                            Row(modifier = Modifier.padding(vertical = 3.dp)) {
                                Text("• ", color = CyanAccent, fontSize = 13.sp)
                                Text(reason, color = Color.White, fontSize = 12.sp, lineHeight = 16.sp)
                            }
                        }

                        if (result.tamper.indicatorsFound.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Tamper Indicators Detected:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DangerRed
                            )
                            result.tamper.indicatorsFound.forEach { ind ->
                                Text(
                                    text = "  [${ind.severity}] ${ind.name}: ${ind.description}",
                                    color = DangerRed,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Recommended Next Action Pill
                ReferencePillCard(
                    title = "Recommended Action",
                    subtitle = result.deterministicEval.recommendedNextAction,
                    icon = Icons.Default.TipsAndUpdates,
                    iconBgColor = VibrantEmeraldBadge
                )

                // Return to Dashboard Action Button
                ReferenceActionButton(
                    text = "Return to Dashboard",
                    leadingIcon = Icons.Default.Home,
                    onClick = onDone,
                    modifier = Modifier.testTag("done_result_button")
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
