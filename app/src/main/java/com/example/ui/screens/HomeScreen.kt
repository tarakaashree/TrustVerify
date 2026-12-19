package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.repository.AuthState
import com.example.data.repository.GuestLifecycleManager
import com.example.sample.SampleScenario
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun HomeScreen(
    authState: AuthState,
    guestLifecycleManager: GuestLifecycleManager,
    onStartVerification: () -> Unit,
    onSelectSampleScenario: (SampleScenario) -> Unit,
    onViewHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Reference-style Glowing Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .shadow(8.dp, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_trustverify_logo),
                            contentDescription = "Logo",
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "TrustVerify",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = Color.White,
                            letterSpacing = (-0.3).sp
                        )
                        Text(
                            text = "Sovereign Document Intelligence",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.75f),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onViewHistory,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.15f))
                    ) {
                        Icon(Icons.Default.History, contentDescription = "History", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.15f))
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Editorial Display Hero Title
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    ReferenceDisplayHeadline(
                        regularPrefix = "Verify any document\n",
                        italicAccent = "in seconds",
                        regularSuffix = ""
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Active Session Pill Card
                item {
                    when (authState) {
                        is AuthState.GuestUser -> {
                            val remainingMillis = guestLifecycleManager.calculateRemainingMillis(authState.guestSession)
                            val formattedTime = guestLifecycleManager.formatRemainingTime(remainingMillis)
                            ReferencePillCard(
                                title = "Guest Session Active",
                                subtitle = "Auto-Purge in $formattedTime • Zero traces kept",
                                icon = Icons.Default.Timer,
                                iconBgColor = VibrantCoralBadge,
                                trailingBadge = {
                                    Surface(
                                        color = Color(0xFFFFE4E6),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "7 DAYS",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFFBE123C),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            )
                        }
                        is AuthState.AuthenticatedUser -> {
                            ReferencePillCard(
                                title = authState.user.fullName,
                                subtitle = "${authState.user.email} • Cloud Synchronized",
                                icon = Icons.Default.VerifiedUser,
                                iconBgColor = VibrantEmeraldBadge,
                                trailingBadge = {
                                    Surface(
                                        color = Color(0xFFD1FAE5),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "AUTHENTICATED",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF065F46),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            )
                        }
                        AuthState.Unauthenticated -> {}
                    }
                }

                // Interactive Flying Document Preview Card
                item {
                    Surface(
                        color = FrostedCardSurface,
                        shape = RoundedCornerShape(28.dp),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, FrostedCardOutline, RoundedCornerShape(28.dp))
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "In-Flight Document Dock",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                                Surface(
                                    color = AuraCobaltBlue.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "LIVE MOTION",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CyanAccent,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            DocumentFloatingSettlementAnimation(
                                isSettling = true,
                                title = "Sovereign Passport & ID Pass",
                                docBadge = "VERIFIED DOCK"
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "High-security tamper forensics, font consistency, and UIDAI / ICAO checksums are computed instantly on-device.",
                                fontSize = 12.sp,
                                color = TextMuted,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                // Primary Start Verification Action Button
                item {
                    ReferenceActionButton(
                        text = "Verify New Document",
                        leadingIcon = Icons.Default.DocumentScanner,
                        onClick = onStartVerification,
                        modifier = Modifier.testTag("start_verification_button")
                    )
                }

                // Section Header: Fictional Test Scenarios
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(VibrantLilacBadge),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Science, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Test Verification Scenarios",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Sample synthetic credentials with deterministic outcome guarantees",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // List of 5 Sample Scenarios in Stadium Frosted Style
                items(SampleScenario.values()) { scenario ->
                    ReferenceScenarioPill(
                        scenario = scenario,
                        onSelect = { onSelectSampleScenario(scenario) }
                    )
                }
            }
        }
    }
}

@Composable
fun ReferenceScenarioPill(
    scenario: SampleScenario,
    onSelect: () -> Unit
) {
    val (badgeBg, badgeText) = when (scenario.expectedOutcome) {
        "VERIFIED" -> Color(0xFFD1FAE5) to Color(0xFF065F46)
        "REJECTED" -> Color(0xFFFFE4E6) to Color(0xFFBE123C)
        "STEP_UP_VERIFICATION" -> Color(0xFFFEF3C7) to Color(0xFF92400E)
        else -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
    }

    val iconBg = when (scenario.expectedOutcome) {
        "VERIFIED" -> VibrantEmeraldBadge
        "REJECTED" -> VibrantCoralBadge
        "STEP_UP_VERIFICATION" -> VibrantAmberBadge
        else -> VibrantIndigoBadge
    }

    Surface(
        color = FrostedPillLavender,
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect() }
            .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(26.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (scenario.expectedOutcome) {
                        "VERIFIED" -> Icons.Default.Check
                        "REJECTED" -> Icons.Default.Close
                        "STEP_UP_VERIFICATION" -> Icons.Default.Warning
                        else -> Icons.Default.HelpOutline
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = scenario.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = DarkPillText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = scenario.description,
                    fontSize = 11.sp,
                    color = DarkPillSubtext,
                    lineHeight = 15.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "Expected: ${scenario.expectedOutcome}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeText,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            FilledTonalButton(
                onClick = onSelect,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = AuraBrightIndigo),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text("Test", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 12.sp)
            }
        }
    }
}
