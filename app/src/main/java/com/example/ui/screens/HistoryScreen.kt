package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.repository.AuthState
import com.example.pipeline.VerificationOutcome
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.HistoryViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    historyViewModel: HistoryViewModel,
    authState: AuthState,
    onBack: () -> Unit
) {
    val uiState by historyViewModel.uiState.collectAsState()
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    LaunchedEffect(authState) {
        historyViewModel.loadHistoryForActor(authState)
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
                        text = "Verification History",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Encrypted historical forensics ledger",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Search Field in Stadium Pill
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = { historyViewModel.setSearchQuery(it) },
                    placeholder = { Text("Search by holder name, doc ID or type...", color = TextSubtle) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = CyanAccent) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyanAccent,
                        unfocusedBorderColor = FrostedCardOutline,
                        focusedContainerColor = FrostedCardSurface,
                        unfocusedContainerColor = FrostedCardSurface,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    singleLine = true,
                    shape = RoundedCornerShape(26.dp)
                )

                // Filter Stadium Chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ALL" to "All",
                        "VERIFIED" to "Verified",
                        "STEP_UP_VERIFICATION" to "Step-Up",
                        "NEEDS_REVIEW" to "Review",
                        "REJECTED" to "Rejected"
                    ).forEach { (key, label) ->
                        val isSelected = uiState.selectedFilter == key
                        Surface(
                            color = if (isSelected) Color.White else FrostedCardSurface,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .clickable { historyViewModel.setFilter(key) }
                                .border(1.dp, if (isSelected) Color.White else FrostedCardOutline, RoundedCornerShape(18.dp))
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) DarkPillText else Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (uiState.filteredSessions.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (uiState.searchQuery.isNotBlank()) "No records match search query." else "No verification history recorded.",
                                color = TextMuted,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(uiState.filteredSessions, key = { it.id }) { session ->
                            val outcome = try {
                                VerificationOutcome.valueOf(session.resultStatus)
                            } catch (e: Exception) {
                                VerificationOutcome.NEEDS_REVIEW
                            }

                            Surface(
                                color = FrostedPillLavender,
                                shape = RoundedCornerShape(24.dp),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { historyViewModel.selectSessionForDetail(session) }
                                    .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = session.documentType,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = DarkPillText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        StatusBadge(outcome = outcome, modifier = Modifier.widthIn(min = 92.dp))
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Trust Score: ${session.trustScore}/100",
                                            fontSize = 13.sp,
                                            color = AuraBrightIndigo,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = dateFormat.format(Date(session.createdAt)),
                                            fontSize = 11.sp,
                                            color = DarkPillSubtext,
                                            maxLines = 1
                                        )
                                    }

                                    if (!session.extractedName.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "Holder: ${session.extractedName} (${session.extractedDocNumberMasked ?: "N/A"})",
                                            fontSize = 12.sp,
                                            color = DarkPillSubtext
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

    // Detail Dialog
    uiState.selectedSessionForDetail?.let { session ->
        val outcome = try {
            VerificationOutcome.valueOf(session.resultStatus)
        } catch (e: Exception) {
            VerificationOutcome.NEEDS_REVIEW
        }

        Dialog(onDismissRequest = { historyViewModel.selectSessionForDetail(null) }) {
            Surface(
                color = CardNavySurface,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, FrostedCardOutline, RoundedCornerShape(26.dp))
                    .padding(4.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = session.documentType,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                        IconButton(onClick = { historyViewModel.selectSessionForDetail(null) }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    StatusBadge(outcome = outcome)
                    Spacer(modifier = Modifier.height(14.dp))

                    Text("Trust Score: ${session.trustScore}/100", color = CyanAccent, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text("Risk Level: ${session.riskLevel}", color = WarningAmber, fontSize = 12.sp)
                    Text("Verified: ${dateFormat.format(Date(session.createdAt))}", color = TextMuted, fontSize = 12.sp)

                    Spacer(modifier = Modifier.height(12.dp))

                    if (!session.extractedName.isNullOrBlank()) {
                        Text("Holder Name: ${session.extractedName}", color = Color.White, fontSize = 13.sp)
                    }
                    if (!session.extractedDocNumberMasked.isNullOrBlank()) {
                        Text("Document ID: ${session.extractedDocNumberMasked}", color = Color.White, fontSize = 13.sp)
                    }
                    if (!session.summaryReasons.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Evaluation Reason: ${session.summaryReasons}", color = TextMuted, fontSize = 12.sp, lineHeight = 16.sp)
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = { historyViewModel.deleteSession(session.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = DangerRed)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { historyViewModel.selectSessionForDetail(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = AuraElectricBlue),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text("Close", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
