package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AuthViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AuthScreen(
    authViewModel: AuthViewModel,
    onAuthSuccess: () -> Unit
) {
    val uiState by authViewModel.uiState.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0: Login, 1: Signup, 2: Reset Password
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var enteredOtp by remember { mutableStateOf("") }

    val pendingOtp = uiState.pendingOtp

    AuraBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Reference Logo Mark (Radiant Star Badge)
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .shadow(16.dp, CircleShape, spotColor = AuraMagentaPink),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_trustverify_logo),
                    contentDescription = "TrustVerify Logo",
                    modifier = Modifier.size(50.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Bold Italic Reference Display Headline
            ReferenceDisplayHeadline(
                regularPrefix = "Verify your credentials\n",
                italicAccent = "twice as fast",
                regularSuffix = "."
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Privacy-First Sovereign Identity & Zero-Trust Verification",
                fontSize = 13.sp,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Error or Success Banner
            uiState.errorMessage?.let { error ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = DangerContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .border(1.dp, DangerRed.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.Default.Error, contentDescription = null, tint = DangerRed)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = error, color = Color.White, fontSize = 13.sp)
                    }
                }
            }

            uiState.successMessage?.let { msg ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = EmeraldContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp)
                        .border(1.dp, EmeraldLight.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldLight)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(text = msg, color = Color.White, fontSize = 13.sp)
                    }
                }
            }

            // ==============================================================
            // IF PENDING OTP: Dedicated Official Email Verification Screen
            // ==============================================================
            if (pendingOtp != null && false) {
                Surface(
                    color = FrostedPillLavender,
                    shape = RoundedCornerShape(28.dp),
                    shadowElevation = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(28.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(VibrantIndigoBadge),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MarkEmailRead,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Official Email Verification",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = DarkPillText
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "We sent a 6-digit single-use verification code to:",
                            fontSize = 12.sp,
                            color = DarkPillSubtext,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = pendingOtp.email,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = AuraBrightIndigo,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Official Mail Dispatch Status Box
                        val timeStr = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(pendingOtp.sentAt)) }
                        Surface(
                            color = Color.White.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().border(1.dp, Color(0xFFDDD6FE), RoundedCornerShape(16.dp))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = EmeraldDark, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Verification code requested", fontSize = 11.sp, color = EmeraldDark, fontWeight = FontWeight.Bold)
                                    }
                                    Text(timeStr, fontSize = 10.sp, color = DarkPillSubtext)
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Check your inbox and enter the code from the verification email below.", fontSize = 12.sp, color = DarkPillText)

                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    color = Color(0xFFF1F5F9),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Info, contentDescription = null, tint = DarkPillSubtext, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Awaiting inbox code • Code expires in 5 minutes", fontSize = 11.sp, color = DarkPillSubtext)
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // OTP Entry Field
                        OutlinedTextField(
                            value = enteredOtp,
                            onValueChange = { if (it.length <= 6) enteredOtp = it },
                            placeholder = { Text("● ● ● ● ● ●", color = Color(0xFF94A3B8), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                            leadingIcon = { Icon(Icons.Default.VpnKey, contentDescription = null, tint = AuraBrightIndigo) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("otp_code_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AuraBrightIndigo,
                                unfocusedBorderColor = Color(0xFFC7D2FE),
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(
                                textAlign = TextAlign.Center,
                                letterSpacing = 8.sp,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = DarkPillText
                            )
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Verify Button
                        ReferenceActionButton(
                            text = "Verify & Access Account",
                            onClick = {
                                if (enteredOtp.length == 6) {
                                    authViewModel.verifyOtp(enteredOtp, onSuccess = onAuthSuccess)
                                }
                            },
                            enabled = enteredOtp.length == 6 && !uiState.isLoading,
                            isLoading = uiState.isLoading,
                            modifier = Modifier.testTag("verify_otp_button")
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = { authViewModel.resendOtp() }) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = AuraBrightIndigo)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Resend Code", color = AuraBrightIndigo, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { authViewModel.cancelOtp() }) {
                                Text("Edit Email / Cancel", color = DarkPillSubtext, fontSize = 12.sp)
                            }
                        }
                    }
                }
            } else {
                // ==============================================================
                // STANDARD AUTH TABS (Log In, Sign Up, Reset Password)
                // ==============================================================

                // Pill segmented control
                Surface(
                    color = Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(30.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(30.dp))
                        .padding(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        listOf("Log In", "Create Account").forEachIndexed { index, title ->
                            val isSelected = selectedTab == index
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(
                                        if (isSelected) Color.White else Color.Transparent
                                    )
                                    .clickable {
                                        selectedTab = index
                                        authViewModel.clearMessages()
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) DarkPillText else Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Input Card in signature frosted glass
                Surface(
                    color = FrostedCardSurface,
                    shape = RoundedCornerShape(28.dp),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FrostedCardOutline, RoundedCornerShape(28.dp))
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        if (selectedTab == 1) {
                            Text("Your Name", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                placeholder = { Text("Alex J. Chen", color = TextSubtle) },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = AuraCoralRose) },
                                modifier = Modifier.fillMaxWidth().testTag("fullname_input"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = AuraCoralRose,
                                    unfocusedBorderColor = BorderNavy,
                                    focusedContainerColor = CardNavySurface,
                                    unfocusedContainerColor = CardNavySurface,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                shape = RoundedCornerShape(16.dp),
                                singleLine = true
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        Text("Official Email Address", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            placeholder = { Text("name@organization.com", color = TextSubtle) },
                            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = CyanAccent) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            modifier = Modifier.fillMaxWidth().testTag("email_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyanAccent,
                                unfocusedBorderColor = BorderNavy,
                                focusedContainerColor = CardNavySurface,
                                unfocusedContainerColor = CardNavySurface,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            shape = RoundedCornerShape(16.dp),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Text("Password", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            placeholder = { Text("At least 6 characters", color = TextSubtle) },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = VibrantLilacBadge) },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            modifier = Modifier.fillMaxWidth().testTag("password_input"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VibrantLilacBadge, unfocusedBorderColor = BorderNavy,
                                focusedContainerColor = CardNavySurface, unfocusedContainerColor = CardNavySurface,
                                focusedTextColor = Color.White, unfocusedTextColor = Color.White
                            ), shape = RoundedCornerShape(16.dp), singleLine = true
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        Spacer(modifier = Modifier.height(22.dp))

                        // Primary Action Button (Next / Log In / Verify)
                        ReferenceActionButton(
                            text = when (selectedTab) {
                                0 -> "Log In"
                                1 -> "Create Account"
                                else -> "Log In"
                            },
                            onClick = {
                                when (selectedTab) {
                                    0 -> authViewModel.loginWithRegisteredEmail(email, password, onSuccess = onAuthSuccess)
                                    1 -> authViewModel.createAccount(email, password, fullName, onSuccess = onAuthSuccess)
                                    else -> Unit
                                }
                            },
                            isLoading = uiState.isLoading,
                            modifier = Modifier.testTag("auth_action_button")
                        )

                        // If on Login tab, allow quick email OTP login alternative
                        if (false && selectedTab == 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = { authViewModel.requestLoginOtp(email) },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                border = ButtonDefaults.outlinedButtonBorder(enabled = true),
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Icon(Icons.Default.MarkEmailRead, contentDescription = null, modifier = Modifier.size(16.dp), tint = CyanAccent)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Log In via Email OTP Instead", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Feature Pill Cards (Inspired directly by the reference screen)
                Text(
                    text = "Why TrustVerify?",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(modifier = Modifier.height(12.dp))

                ReferencePillCard(
                    title = "Protect your privacy",
                    subtitle = "Zero raw PII transmitted to external AI layers",
                    icon = Icons.Default.PanTool,
                    iconBgColor = VibrantCoralBadge
                )

                Spacer(modifier = Modifier.height(10.dp))

                ReferencePillCard(
                    title = "Strict 7-Day Auto-Purge",
                    subtitle = "Guest sessions & biometric descriptors shredded",
                    icon = Icons.Default.Archive,
                    iconBgColor = VibrantLilacBadge
                )

                Spacer(modifier = Modifier.height(10.dp))

                ReferencePillCard(
                    title = "Encrypted Document Vault",
                    subtitle = "PIN-guarded Aadhaar, DL & Passports on device",
                    icon = Icons.Default.VpnKey,
                    iconBgColor = VibrantIndigoBadge
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Guest Mode Call-to-Action Pill
                ReferencePillCard(
                    title = "Continue as Guest Explorer",
                    subtitle = "Instant access without creating an account",
                    icon = Icons.Default.TouchApp,
                    iconBgColor = VibrantCyanBadge,
                    onClick = {
                        authViewModel.continueAsGuest(onSuccess = onAuthSuccess)
                    },
                    trailingBadge = {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Go",
                            tint = DarkPillSubtext,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    modifier = Modifier.testTag("continue_guest_button")
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
