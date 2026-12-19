package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.VaultDocumentEntity
import com.example.data.repository.AuthState
import com.example.pipeline.SupportedDocumentType
import com.example.sample.SampleDocumentProvider
import com.example.sample.SampleScenario
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.AuthViewModel
import com.example.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SettingsScreen(
    settingsViewModel: SettingsViewModel,
    authViewModel: AuthViewModel,
    authState: AuthState,
    onBack: () -> Unit,
    onLoggedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by settingsViewModel.uiState.collectAsState()

    var showPurgeConfirmDialog by remember { mutableStateOf(false) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    // PIN dialog & state
    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showUnlockPinDialog by remember { mutableStateOf(false) }

    // Slot being uploaded to
    var activeSlotForUpload by remember { mutableStateOf<SupportedDocumentType?>(null) }
    var inspectingDocument by remember { mutableStateOf<VaultDocumentEntity?>(null) }

    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()) }
    val sampleProvider = remember { SampleDocumentProvider(context) }

    LaunchedEffect(authState) {
        settingsViewModel.updateGuestCountdown(authState)
    }

    // Camera launcher for Vault
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp: Bitmap? ->
        val slot = activeSlotForUpload
        if (bmp != null && slot != null) {
            val tempFile = File(context.cacheDir, "vault_upload_temp_${UUID.randomUUID()}.jpg")
            FileOutputStream(tempFile).use { out ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
            }
            settingsViewModel.verifyAndSaveVaultDocument(context, slot, bmp, tempFile)
        }
    }

    // Gallery launcher for Vault
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        val slot = activeSlotForUpload
        if (uri != null && slot != null) {
            scope.launch {
                try {
                    val inputStream = context.contentResolver.openInputStream(uri)
                    val bmp = BitmapFactory.decodeStream(inputStream)
                    if (bmp != null) {
                        val tempFile = File(context.cacheDir, "vault_upload_temp_${UUID.randomUUID()}.jpg")
                        FileOutputStream(tempFile).use { out ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, 90, out)
                        }
                        settingsViewModel.verifyAndSaveVaultDocument(context, slot, bmp, tempFile)
                    }
                } catch (e: Exception) {
                    // Handled gracefully in viewmodel
                }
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
                            text = "Settings & Vault",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                        Text(
                            text = "Privacy controls & personal encrypted vault",
                            fontSize = 11.sp,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }

                IconButton(
                    onClick = { showLogoutConfirmDialog = true },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Logout", tint = VibrantCoralBadge)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // ==========================================
                // 1. USER PROFILE CARD (Pill Shape)
                // ==========================================
                item {
                    val userName = when (authState) {
                        is AuthState.AuthenticatedUser -> authState.user.fullName
                        is AuthState.GuestUser -> "Guest Explorer"
                        AuthState.Unauthenticated -> "Local User"
                    }
                    val userEmail = when (authState) {
                        is AuthState.AuthenticatedUser -> authState.user.email
                        is AuthState.GuestUser -> "Temporary Session (Expires in 7 days)"
                        AuthState.Unauthenticated -> "No registered account"
                    }

                    ReferencePillCard(
                        title = userName,
                        subtitle = userEmail,
                        icon = Icons.Default.Person,
                        iconBgColor = VibrantLilacBadge,
                        trailingBadge = {
                            Surface(
                                color = if (authState is AuthState.AuthenticatedUser) Color(0xFFD1FAE5) else Color(0xFFFEF3C7),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (authState is AuthState.AuthenticatedUser) "VERIFIED" else "GUEST",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (authState is AuthState.AuthenticatedUser) Color(0xFF065F46) else Color(0xFF92400E),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    )
                }

                // ==========================================
                // 2. PIN-PROTECTED PERSONAL DOCUMENT VAULT
                // ==========================================
                item {
                    Surface(
                        color = FrostedCardSurface,
                        shape = RoundedCornerShape(28.dp),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (uiState.isVaultUnlocked) EmeraldLight else FrostedCardOutline, RoundedCornerShape(28.dp))
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(if (uiState.isVaultUnlocked) VibrantEmeraldBadge else VibrantAmberBadge),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isVaultUnlocked) Icons.Default.LockOpen else Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Personal Document Vault",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = Color.White
                                        )
                                        Text(
                                            text = if (uiState.isVaultUnlocked) "Unlocked with Security PIN" else "PIN-Protected Encrypted Storage",
                                            fontSize = 11.sp,
                                            color = if (uiState.isVaultUnlocked) EmeraldLight else TextMuted
                                        )
                                    }
                                }

                                if (uiState.isVaultUnlocked) {
                                    OutlinedButton(
                                        onClick = { settingsViewModel.lockVault() },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                        shape = RoundedCornerShape(16.dp),
                                        border = ButtonDefaults.outlinedButtonBorder(enabled = true)
                                    ) {
                                        Text("Lock", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = "Securely capture and keep your Aadhaar Card, Driving Licence, National ID, Passport Booklet, and Residence Permit. Guarded by your personal Security PIN.",
                                fontSize = 12.sp,
                                color = TextMuted,
                                lineHeight = 16.sp
                            )

                            // Feedback banners
                            uiState.vaultErrorMessage?.let { err ->
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    color = DangerContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(10.dp)) {
                                        Icon(Icons.Default.Cancel, contentDescription = null, tint = DangerRed, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = err, color = Color.White, fontSize = 12.sp, lineHeight = 16.sp)
                                    }
                                }
                            }

                            uiState.vaultSuccessMessage?.let { msg ->
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    color = EmeraldContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = EmeraldLight, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = msg, color = Color.White, fontSize = 12.sp)
                                    }
                                }
                            }

                            if (uiState.isVerifyingVaultDoc) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = EmeraldLight)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Running Document Verification Gate...", fontSize = 12.sp, color = CyanAccent)
                                }
                            }

                            // Lock/Unlock triggers
                            if (!uiState.isVaultUnlocked) {
                                Spacer(modifier = Modifier.height(14.dp))
                                if (!uiState.hasVaultPin) {
                                    ReferenceActionButton(
                                        text = "Set Security Vault PIN",
                                        leadingIcon = Icons.Default.VpnKey,
                                        onClick = {
                                            pinInput = ""
                                            confirmPinInput = ""
                                            showSetPinDialog = true
                                        },
                                        modifier = Modifier.testTag("setup_vault_pin_button")
                                    )
                                } else {
                                    ReferenceActionButton(
                                        text = "Unlock Stored Documents",
                                        leadingIcon = Icons.Default.LockOpen,
                                        onClick = {
                                            pinInput = ""
                                            showUnlockPinDialog = true
                                        },
                                        modifier = Modifier.testTag("unlock_vault_button")
                                    )
                                }
                            }
                        }
                    }
                }

                // ==========================================
                // 3. UNLOCKED SLOTS
                // ==========================================
                if (uiState.isVaultUnlocked) {
                    val slots = listOf(
                        SupportedDocumentType.AADHAAR_CARD,
                        SupportedDocumentType.DRIVERS_LICENSE,
                        SupportedDocumentType.PAN_CARD,
                        SupportedDocumentType.PASSPORT
                    )

                    item {
                        Text(
                            text = "Encrypted Document Slots",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    items(slots) { slot ->
                        val savedDoc = uiState.vaultDocuments.find { it.slotType == slot.name }
                        VaultSlotPillCard(
                            slotType = slot,
                            savedDoc = savedDoc,
                            onCaptureCamera = {
                                activeSlotForUpload = slot
                                cameraLauncher.launch(null)
                            },
                            onUploadGallery = {
                                activeSlotForUpload = slot
                                galleryLauncher.launch("image/*")
                            },
                            onTestSample = {
                                val scenario = when (slot) {
                                    SupportedDocumentType.AADHAAR_CARD -> SampleScenario.AADHAAR_SAMPLE
                                    SupportedDocumentType.DRIVERS_LICENSE -> SampleScenario.CLEAR_VALID
                                    else -> SampleScenario.CLEAR_VALID
                                }
                                val sample = sampleProvider.generateSample(scenario)
                                settingsViewModel.verifyAndSaveVaultDocument(context, slot, sample.bitmap, sample.file)
                            },
                            onInspect = { inspectingDocument = savedDoc },
                            onDelete = { savedDoc?.let { settingsViewModel.deleteVaultDocument(it) } }
                        )
                    }
                }

                // ==========================================
                // 4. CLOUD BACKEND & SYNC STATUS
                // ==========================================
                item {
                    ReferencePillCard(
                        title = "Backend & Cloud Sync",
                        subtitle = if (uiState.supabaseAnonKey.isNotBlank()) "Connected to Supabase PostgreSQL • Protected by .env" else "Offline local SQLite architecture active",
                        icon = Icons.Default.CloudQueue,
                        iconBgColor = VibrantIndigoBadge,
                        trailingBadge = {
                            Surface(
                                color = if (uiState.supabaseAnonKey.isNotBlank()) Color(0xFFD1FAE5) else Color(0xFFE0F2FE),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (uiState.supabaseAnonKey.isNotBlank()) "CLOUD ACTIVE" else "LOCAL VAULT",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (uiState.supabaseAnonKey.isNotBlank()) Color(0xFF065F46) else Color(0xFF0369A1),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    )
                }

                // ==========================================
                // 5. ACCOUNT ACTIONS (Logout & Delete Account)
                // ==========================================
                item {
                    Surface(
                        color = FrostedCardSurface,
                        shape = RoundedCornerShape(26.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, FrostedCardOutline, RoundedCornerShape(26.dp))
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "Account & Session Management",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Manage your access or permanently destroy all biometric & document credentials.",
                                fontSize = 12.sp,
                                color = TextMuted
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedButton(
                                onClick = { showLogoutConfirmDialog = true },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                border = ButtonDefaults.outlinedButtonBorder(enabled = true),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("logout_account_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, tint = VibrantCoralBadge, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Logout of Account", fontWeight = FontWeight.SemiBold, color = Color.White)
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = { showDeleteAccountDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_account_button")
                            ) {
                                Icon(Icons.Default.DeleteForever, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Delete My Account", fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }

                // ==========================================
                // 6. PURGE BUTTON
                // ==========================================
                item {
                    Button(
                        onClick = { showPurgeConfirmDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.12f)),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("purge_data_button")
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, tint = DangerRed)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Purge & Shred Session Cache Now", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    // ==========================================
    // DIALOGS
    // ==========================================

    if (showSetPinDialog) {
        Dialog(onDismissRequest = { showSetPinDialog = false }) {
            Surface(
                color = CardNavySurface,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, FrostedCardOutline, RoundedCornerShape(26.dp)).padding(4.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.VpnKey, contentDescription = null, tint = EmeraldLight, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Set Security Vault PIN", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                    Text("Enter a 4-to-6 digit PIN to protect your stored documents.", fontSize = 12.sp, color = TextMuted, textAlign = TextAlign.Center)

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 6) pinInput = it },
                        label = { Text("New PIN (4-6 digits)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = confirmPinInput,
                        onValueChange = { if (it.length <= 6) confirmPinInput = it },
                        label = { Text("Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showSetPinDialog = false }) {
                            Text("Cancel", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                settingsViewModel.setVaultPin(pinInput, confirmPinInput)
                                showSetPinDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AuraElectricBlue),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text("Set PIN & Unlock", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showUnlockPinDialog) {
        Dialog(onDismissRequest = { showUnlockPinDialog = false }) {
            Surface(
                color = CardNavySurface,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, FrostedCardOutline, RoundedCornerShape(26.dp)).padding(4.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = EmeraldLight, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Enter Security Vault PIN", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                    Text("Please authenticate to view your personal documents.", fontSize = 12.sp, color = TextMuted)

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { if (it.length <= 6) pinInput = it },
                        label = { Text("Vault PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth().testTag("enter_vault_pin_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { showUnlockPinDialog = false }) {
                            Text("Cancel", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                settingsViewModel.unlockVault(pinInput)
                                showUnlockPinDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AuraElectricBlue),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.testTag("submit_vault_pin_button")
                        ) {
                            Text("Unlock", fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showLogoutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmDialog = false },
            title = { Text("Logout of Account", fontWeight = FontWeight.Bold, color = Color.White) },
            text = { Text("Are you sure you want to log out? Your encrypted vault documents will remain safely stored on this device until you log back in.", color = TextMuted, fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirmDialog = false
                        authViewModel.logout(onLoggedOut)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningAmber)
                ) {
                    Text("Logout", fontWeight = FontWeight.Bold, color = Color.Black)
                }
            },
            dismissButton = { TextButton(onClick = { showLogoutConfirmDialog = false }) { Text("Cancel", color = TextMuted) } },
            containerColor = CardNavySurface
        )
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Permanently Delete Account?", fontWeight = FontWeight.Bold, color = DangerRed) },
            text = { Text("DANGER: This action permanently deletes your account and shreds all verified personal documents stored in the vault.", color = Color.White, fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteAccountDialog = false
                        authViewModel.deleteAccount(onDeleted = onLoggedOut)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Permanently Delete", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel", color = TextMuted) } },
            containerColor = CardNavySurface
        )
    }

    if (showPurgeConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showPurgeConfirmDialog = false },
            title = { Text("Confirm Session Purge", fontWeight = FontWeight.Bold, color = DangerRed) },
            text = { Text("This action immediately shreds all documents and session state from on-device storage.", color = Color.White, fontSize = 13.sp) },
            confirmButton = {
                Button(
                    onClick = {
                        showPurgeConfirmDialog = false
                        settingsViewModel.purgeCurrentSessionData(authState) { onLoggedOut() }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Confirm Purge", fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = { TextButton(onClick = { showPurgeConfirmDialog = false }) { Text("Cancel", color = TextMuted) } },
            containerColor = CardNavySurface
        )
    }

    inspectingDocument?.let { doc ->
        val file = File(doc.filePath)
        val bmp = remember(doc.filePath) {
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }

        Dialog(onDismissRequest = { inspectingDocument = null }) {
            Surface(
                color = CardNavySurface,
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, FrostedCardOutline, RoundedCornerShape(26.dp)).padding(4.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(text = doc.slotType.replace("_", " "), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                        IconButton(onClick = { inspectingDocument = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = TextMuted)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Document Preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(16.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Document Number: ${doc.extractedDocNumberMasked ?: "N/A"}", color = CyanAccent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text("Holder: ${doc.extractedHolderName ?: "Verified Holder"}", color = Color.White, fontSize = 12.sp)

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { inspectingDocument = null },
                        colors = ButtonDefaults.buttonColors(containerColor = AuraElectricBlue),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun VaultSlotPillCard(
    slotType: SupportedDocumentType,
    savedDoc: VaultDocumentEntity?,
    onCaptureCamera: () -> Unit,
    onUploadGallery: () -> Unit,
    onTestSample: () -> Unit,
    onInspect: () -> Unit,
    onDelete: () -> Unit
) {
    val isSaved = savedDoc != null

    Surface(
        color = FrostedPillLavender,
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(if (isSaved) VibrantEmeraldBadge else VibrantIndigoBadge),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when (slotType) {
                                SupportedDocumentType.AADHAAR_CARD -> Icons.Default.Badge
                                SupportedDocumentType.DRIVERS_LICENSE -> Icons.Default.DirectionsCar
                                SupportedDocumentType.PAN_CARD -> Icons.Default.CreditCard
                                SupportedDocumentType.PASSPORT -> Icons.Default.FlightTakeoff
                                else -> Icons.Default.PermIdentity
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = slotType.label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = DarkPillText
                    )
                }

                Surface(
                    color = if (isSaved) Color(0xFFD1FAE5) else Color(0xFFE2E8F0),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = if (isSaved) "SAVED" else "EMPTY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSaved) Color(0xFF065F46) else Color(0xFF475569),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isSaved) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = savedDoc?.extractedDocNumberMasked ?: "Verified ID",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = AuraBrightIndigo,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Holder: ${savedDoc?.extractedHolderName ?: "Verified Holder"}",
                            fontSize = 11.sp,
                            color = DarkPillSubtext
                        )
                    }

                    Row {
                        OutlinedButton(
                            onClick = onInspect,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text("View", fontSize = 11.sp, color = DarkPillText, fontWeight = FontWeight.Bold)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = DangerRed)
                        }
                    }
                }
            } else {
                Text(
                    text = "No credential saved. Upload is strictly verified against ${slotType.label} markers.",
                    fontSize = 11.sp,
                    color = DarkPillSubtext,
                    lineHeight = 15.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCaptureCamera,
                        colors = ButtonDefaults.buttonColors(containerColor = AuraElectricBlue),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Capture", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onUploadGallery,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp), tint = DarkPillText)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Upload", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DarkPillText)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = onTestSample,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "★ Load Sample ${slotType.label} (UIDAI/Gov format)",
                        fontSize = 11.sp,
                        color = AuraBrightIndigo,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
