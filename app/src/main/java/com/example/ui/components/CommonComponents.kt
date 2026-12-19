package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.ripple
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pipeline.RiskLevel
import com.example.pipeline.VerificationOutcome
import com.example.ui.theme.*
import kotlin.math.cos
import kotlin.math.sin

/**
 * Atmospheric background wrapper featuring the reference image's luminous multi-stop mesh aura gradient
 * with subtle ambient pulsing.
 */
@Composable
fun AuraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "aura_pulse")
    val pulseOffset by infiniteTransition.animateFloat(
        initialValue = -80f,
        targetValue = 80f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_offset"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF2E0854), // Deep Royal Violet Top
                        Color(0xFF3B1278),
                        Color(0xFF7E22CE), // Radiant Violet
                        Color(0xFFBE185D), // Magenta Rose
                        Color(0xFFE11D48), // Fiery Coral
                        Color(0xFF1D4ED8), // Vivid Cobalt Blue Bottom
                        Color(0xFF0F172A)  // Dark Anchor
                    ),
                    startY = 0f,
                    endY = 2400f
                )
            )
    ) {
        // Decorative ambient glow spots
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFE11D48).copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.85f + pulseOffset, size.height * 0.35f),
                    radius = size.width * 0.65f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2563EB).copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(size.width * 0.15f - pulseOffset, size.height * 0.75f),
                    radius = size.width * 0.70f
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF9333EA).copy(alpha = 0.30f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.15f),
                    radius = size.width * 0.55f
                )
            )
        }

        content()
    }
}

/**
 * Distinctive Paper Document Flying & Settlement Animation Component.
 * Documents float from ambient space, tilt in perspective, glide toward the phone screen viewport,
 * and settle cleanly with an energetic spring settling motion upon upload / processing complete.
 */
@Composable
fun DocumentFloatingSettlementAnimation(
    isSettling: Boolean,
    title: String = "Identity Document",
    docBadge: String = "OFFICIAL ID",
    onSettledComplete: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var hasSettledTriggered by remember { mutableStateOf(false) }

    val animProgress = remember { Animatable(if (isSettling) 0f else 1f) }

    LaunchedEffect(isSettling) {
        if (isSettling) {
            animProgress.snapTo(0f)
            animProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
            if (!hasSettledTriggered) {
                hasSettledTriggered = true
                onSettledComplete()
            }
        }
    }

    val progress = animProgress.value

    // 3D glide coordinates:
    // Starts floating high above viewport, tilted -18 degrees, rotated, and scaled up
    // Settles down into the center dock at 0 offset, 0 rotation, perfectly aligned.
    val translateY = (1f - progress) * -180f
    val rotationZ = (1f - progress) * -14f
    val rotationX = (1f - progress) * 22f
    val scale = 0.85f + (progress * 0.15f)
    val paperAlpha = (0.2f + (progress * 0.8f)).coerceIn(0f, 1f)
    val glowColor = if (progress > 0.8f) EmeraldLight else AuraCoralRose

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp),
        contentAlignment = Alignment.Center
    ) {
        // Ambient docking target ring (simulating phone receiving surface)
        Box(
            modifier = Modifier
                .width(280.dp)
                .height(170.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            glowColor.copy(alpha = 0.7f),
                            Color.White.copy(alpha = 0.2f),
                            glowColor.copy(alpha = 0.5f)
                        )
                    ),
                    shape = RoundedCornerShape(24.dp)
                )
        )

        // Trailing particle sparks when document is flying
        if (progress in 0.1f..0.95f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f + translateY)
                for (i in 0..8) {
                    val angle = (i * 45f + progress * 360f) * (Math.PI.toFloat() / 180f)
                    val dist = (1f - progress) * 70f + 20f
                    val px = center.x + cos(angle) * dist
                    val py = center.y + sin(angle) * dist
                    drawCircle(
                        color = if (i % 2 == 0) Color(0xFFF43F5E) else Color(0xFF38BDF8),
                        radius = (1f - progress) * 4.5f,
                        center = Offset(px, py)
                    )
                }
            }
        }

        // The In-flight Paper Document Card
        Box(
            modifier = Modifier
                .graphicsLayer {
                    this.translationY = translateY
                    this.rotationZ = rotationZ
                    this.rotationX = rotationX
                    this.scaleX = scale
                    this.scaleY = scale
                    this.alpha = paperAlpha
                    this.cameraDistance = 12f * density
                }
                .width(260.dp)
                .height(155.dp)
                .shadow(
                    elevation = if (progress > 0.8f) 18.dp else 30.dp,
                    shape = RoundedCornerShape(20.dp),
                    spotColor = glowColor,
                    ambientColor = Color.Black
                )
                .clip(RoundedCornerShape(20.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFFAFAFA),
                            Color(0xFFF1F5F9),
                            Color(0xFFE2E8F0)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = Color.White,
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(AuraElectricBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color(0xFF0F172A)
                        )
                    }

                    Surface(
                        color = Color(0xFFEDE9FE),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = docBadge,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = AuraBrightIndigo,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Middle watermarked lines
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.width(110.dp).height(7.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFCBD5E1)))
                    Box(modifier = Modifier.width(160.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFE2E8F0)))
                    Box(modifier = Modifier.width(80.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFE2E8F0)))
                }

                // Bottom security footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = if (progress > 0.8f) EmeraldPrimary else AuraVividPurple,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (progress > 0.8f) "SETTLED & ENCRYPTED" else "IN-FLIGHT CAPTURE...",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (progress > 0.8f) EmeraldDark else AuraBrightIndigo
                        )
                    }
                    Text(
                        text = "●●●● 8912",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }
    }
}

/**
 * Signature Reference-style Frosted Pill Card (like "Protect your privacy", "Auto-archives old tabs").
 * Soft lavender translucent pill shape with rounded stadium corners and vibrant left badge icon.
 */
@Composable
fun ReferencePillCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color = Color.White,
    iconBgColor: Color = VibrantCoralBadge,
    onClick: (() -> Unit)? = null,
    trailingBadge: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(26.dp)

    Surface(
        color = FrostedPillLavender,
        shape = shape,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(),
                        onClick = onClick
                    )
                } else Modifier
            )
            .border(1.dp, Color.White.copy(alpha = 0.5f), shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Distinct circular icon badge
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = DarkPillText,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontWeight = FontWeight.Normal,
                    fontSize = 12.sp,
                    color = DarkPillSubtext,
                    lineHeight = 16.sp
                )
            }

            if (trailingBadge != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailingBadge()
            }
        }
    }
}

/**
 * Full-width Stadium Action Button (matching reference's bold pill "Next" / "Browse for Me")
 */
@Composable
fun ReferenceActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    val buttonShape = RoundedCornerShape(30.dp)

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = buttonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.White.copy(alpha = 0.12f)
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .shadow(
                elevation = if (enabled) 12.dp else 0.dp,
                shape = buttonShape,
                spotColor = AuraElectricBlue
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (enabled) {
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF2563EB), // Electric Cobalt
                                Color(0xFF4F46E5), // Indigo
                                Color(0xFF6D28D9)  // Royal Violet
                            )
                        )
                    } else {
                        Brush.horizontalGradient(
                            listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.15f))
                        )
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = Color.White,
                    strokeWidth = 2.5.dp
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (leadingIcon != null) {
                        Icon(
                            imageVector = leadingIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.2.sp
                    )
                }
            }
        }
    }
}

/**
 * Editorial Reference Headline Text with expressive bold italic styling
 */
@Composable
fun ReferenceDisplayHeadline(
    regularPrefix: String,
    italicAccent: String,
    regularSuffix: String = "",
    modifier: Modifier = Modifier
) {
    Text(
        text = androidx.compose.ui.text.buildAnnotatedString {
            append(regularPrefix)
            pushStyle(
                androidx.compose.ui.text.SpanStyle(
                    fontStyle = FontStyle.Italic,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )
            )
            append(italicAccent)
            pop()
            append(regularSuffix)
        },
        fontSize = 32.sp,
        fontWeight = FontWeight.ExtraBold,
        lineHeight = 38.sp,
        color = Color.White,
        textAlign = TextAlign.Center,
        letterSpacing = (-0.5).sp,
        modifier = modifier
    )
}

// -------------------------------------------------------------
// Preserved Verification Status Badges & Evaluation Gauges
// -------------------------------------------------------------

@Composable
fun StatusBadge(
    outcome: VerificationOutcome,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor, icon) = when (outcome) {
        VerificationOutcome.VERIFIED -> Triple(EmeraldContainer, OnEmeraldContainer, Icons.Default.CheckCircle)
        VerificationOutcome.STEP_UP_VERIFICATION -> Triple(WarningContainer, WarningAmber, Icons.Default.Warning)
        VerificationOutcome.NEEDS_REVIEW -> Triple(CyanContainer, OnCyanContainer, Icons.Default.Info)
        VerificationOutcome.REJECTED -> Triple(DangerContainer, DangerRed, Icons.Default.Cancel)
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.border(1.dp, textColor.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = outcome.label,
                tint = textColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = outcome.label.uppercase(),
                color = textColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun RiskLevelChip(
    riskLevel: RiskLevel,
    modifier: Modifier = Modifier
) {
    val (color, label) = when (riskLevel) {
        RiskLevel.LOW -> EmeraldLight to "Low Risk"
        RiskLevel.MEDIUM -> WarningAmber to "Medium Risk"
        RiskLevel.HIGH -> Color(0xFFF97316) to "High Risk"
        RiskLevel.CRITICAL -> DangerRed to "Critical Risk"
    }

    Surface(
        color = color.copy(alpha = 0.20f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = color,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun TrustScoreGauge(
    score: Int,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = score / 100f,
        animationSpec = tween(1000),
        label = "score_anim"
    )

    val scoreColor = when {
        score >= 75 -> EmeraldPrimary
        score >= 50 -> WarningAmber
        else -> DangerRed
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(130.dp)
    ) {
        CircularProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier.size(130.dp),
            strokeWidth = 10.dp,
            color = scoreColor,
            trackColor = Color.White.copy(alpha = 0.12f)
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
            Text(
                text = "TRUST SCORE",
                fontSize = 10.sp,
                color = TextMuted,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun MetricProgressBar(
    label: String,
    score: Float,
    statusText: String,
    isPassing: Boolean,
    modifier: Modifier = Modifier
) {
    val clampedScore = score.coerceIn(0f, 1f)
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White
            )
            Text(
                text = "$statusText (${(clampedScore * 100).toInt()}%)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isPassing) EmeraldLight else WarningAmber
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { clampedScore },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = if (isPassing) EmeraldPrimary else WarningAmber,
            trackColor = Color.White.copy(alpha = 0.15f)
        )
    }
}

@Composable
fun MaskedFieldRow(
    label: String,
    value: String?,
    isValid: Boolean,
    modifier: Modifier = Modifier
) {
    MaskedFieldRow(
        label = label,
        value = value,
        confidence = if (isValid) 0.95f else 0.5f,
        icon = Icons.Default.Badge,
        modifier = modifier
    )
}

@Composable
fun MaskedFieldRow(
    label: String,
    value: String?,
    confidence: Float,
    icon: ImageVector = Icons.Default.Badge,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CyanAccent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                color = TextMuted
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value ?: "Not Extracted",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (value != null) Color.White else TextMuted
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = if (confidence >= 0.70f) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (confidence >= 0.70f) EmeraldLight else WarningAmber,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
