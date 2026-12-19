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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.DocumentStorageManager
import com.example.pipeline.FileValidator
import com.example.pipeline.FileValidationResult
import com.example.pipeline.SupportedDocumentType
import com.example.sample.SampleDocumentProvider
import com.example.sample.SampleScenario
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun UploadScreen(
    storageManager: DocumentStorageManager,
    initialSampleScenario: SampleScenario? = null,
    onBack: () -> Unit,
    onProceedToQuality: (Bitmap, File, SupportedDocumentType, String?, String?, Boolean, Boolean, List<String>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedDocType by remember { mutableStateOf(SupportedDocumentType.DRIVERS_LICENSE) }
    var userFullName by remember { mutableStateOf("Alex J. Chen") }
    var userDobYear by remember { mutableStateOf("1990") }

    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedFile by remember { mutableStateOf<File?>(null) }
    var fileValidationResult by remember { mutableStateOf<FileValidationResult?>(null) }
    var isSampleDoc by remember { mutableStateOf(false) }
    var isKnownAltered by remember { mutableStateOf(false) }
    var preloadedText by remember { mutableStateOf<List<String>>(emptyList()) }

    var isSettlingAnimationActive by remember { mutableStateOf(false) }

    val fileValidator = remember { FileValidator() }
    val sampleProvider = remember { SampleDocumentProvider(context) }

    // Auto-load initial scenario if selected from home
    LaunchedEffect(initialSampleScenario) {
        if (initialSampleScenario != null) {
            val payload = sampleProvider.generateSample(initialSampleScenario)
            selectedBitmap = payload.bitmap
            selectedFile = payload.file
            fileValidationResult = fileValidator.validateFile(payload.file)
            isSampleDoc = true
            isKnownAltered = payload.isKnownAltered
            preloadedText = payload.rawText
            selectedDocType = when (initialSampleScenario) {
                SampleScenario.AADHAAR_SAMPLE -> SupportedDocumentType.AADHAAR_CARD
                SampleScenario.UNSUPPORTED_DOC -> SupportedDocumentType.UNKNOWN
                else -> SupportedDocumentType.DRIVERS_LICENSE
            }
            isSettlingAnimationActive = true
        }
    }

    // Photo Picker launcher
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val stored = storageManager.saveUploadedFile(uri, "uploaded_id.jpg")
                val file = File(stored.filePath)
                val bmp = BitmapFactory.decodeFile(stored.filePath)
                if (bmp != null) {
                    selectedBitmap = bmp
                    selectedFile = file
                    fileValidationResult = fileValidator.validateFile(file)
                    isSampleDoc = false
                    isKnownAltered = false
                    preloadedText = emptyList()
                    isSettlingAnimationActive = true
                }
            }
        }
    }

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp: Bitmap? ->
        if (bmp != null) {
            scope.launch {
                val stored = storageManager.saveBitmap(bmp, isSelfie = false)
                val file = File(stored.filePath)
                selectedBitmap = bmp
                selectedFile = file
                fileValidationResult = fileValidator.validateFile(file)
                isSampleDoc = false
                isKnownAltered = false
                preloadedText = emptyList()
                isSettlingAnimationActive = true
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
                        text = "Upload Document",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Zero-knowledge hardware isolated parsing",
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
                // Category Pill Selection
                Text(
                    text = "1. Document Category",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                val docTypes = listOf(
                    SupportedDocumentType.AADHAAR_CARD,
                    SupportedDocumentType.DRIVERS_LICENSE,
                    SupportedDocumentType.PAN_CARD,
                    SupportedDocumentType.PASSPORT
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    docTypes.forEach { type ->
                        val isSelected = selectedDocType == type
                        Surface(
                            color = if (isSelected) Color.White else FrostedCardSurface,
                            shape = RoundedCornerShape(20.dp),
                            shadowElevation = if (isSelected) 6.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedDocType = type }
                                .border(
                                    1.dp,
                                    if (isSelected) Color.White else FrostedCardOutline,
                                    RoundedCornerShape(20.dp)
                                )
                        ) {
                            Text(
                                text = when (type) {
                                    SupportedDocumentType.AADHAAR_CARD -> "Aadhaar\nCard"
                                    SupportedDocumentType.DRIVERS_LICENSE -> "Driving\nLicence"
                                    SupportedDocumentType.PAN_CARD -> "PAN\nCard"
                                    SupportedDocumentType.PASSPORT -> "Passport\nBooklet"
                                    else -> type.label
                                },
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) DarkPillText else Color.White,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                textAlign = TextAlign.Center,
                                lineHeight = 14.sp
                            )
                        }
                    }
                }

                // In-Flight Document Flight & Settlement Visualizer
                DocumentFloatingSettlementAnimation(
                    isSettling = isSettlingAnimationActive,
                    title = selectedDocType.label,
                    docBadge = if (selectedBitmap != null) "CAPTURED" else "READY TO DOCK"
                )

                // Capture / Upload Actions (Stadium Pills)
                Text(
                    text = "2. Capture or Upload File",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReferencePillCard(
                        title = "Camera",
                        subtitle = "Live capture",
                        icon = Icons.Default.CameraAlt,
                        iconBgColor = VibrantCoralBadge,
                        onClick = { cameraLauncher.launch(null) },
                        modifier = Modifier.weight(1f)
                    )

                    ReferencePillCard(
                        title = "Gallery",
                        subtitle = "Select file",
                        icon = Icons.Default.PhotoLibrary,
                        iconBgColor = VibrantLilacBadge,
                        onClick = { galleryLauncher.launch("image/*") },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Sample Test Button
                Surface(
                    color = FrostedCardSurface,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            val payload = sampleProvider.generateSample(SampleScenario.CLEAR_VALID)
                            selectedBitmap = payload.bitmap
                            selectedFile = payload.file
                            fileValidationResult = fileValidator.validateFile(payload.file)
                            isSampleDoc = true
                            isKnownAltered = false
                            preloadedText = payload.rawText
                            selectedDocType = SupportedDocumentType.DRIVERS_LICENSE
                            isSettlingAnimationActive = true
                        }
                        .border(1.dp, FrostedCardOutline, RoundedCornerShape(24.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(VibrantAmberBadge),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Science, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Load Valid Driver License Sample",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                            Text(
                                text = "Auto-fills valid test document with clean checksums",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }
                }

                // Optional Identity Matching Inputs
                Surface(
                    color = FrostedCardSurface,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, FrostedCardOutline, RoundedCornerShape(24.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "3. Cross-Match Information (Optional)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = userFullName,
                                onValueChange = { userFullName = it },
                                label = { Text("Holder Name") },
                                modifier = Modifier.weight(0.65f),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CyanAccent,
                                    unfocusedBorderColor = BorderNavy,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )

                            OutlinedTextField(
                                value = userDobYear,
                                onValueChange = { userDobYear = it },
                                label = { Text("Birth Year") },
                                modifier = Modifier.weight(0.35f),
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CyanAccent,
                                    unfocusedBorderColor = BorderNavy,
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )
                        }
                    }
                }

                // Document Preview Card if image selected
                selectedBitmap?.let { bmp ->
                    Surface(
                        color = FrostedCardSurface,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, FrostedCardOutline, RoundedCornerShape(24.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.Black),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Document Preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )

                                if (isSampleDoc) {
                                    Surface(
                                        color = DangerRed.copy(alpha = 0.9f),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                                    ) {
                                        Text(
                                            text = "SAMPLE — NOT A REAL ID",
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            fileValidationResult?.let { res ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = selectedFile?.name ?: "document.jpg",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "${res.fileSize / 1024} KB • ${res.mimeType} • ${bmp.width}x${bmp.height}px",
                                            fontSize = 11.sp,
                                            color = TextMuted
                                        )
                                    }

                                    Surface(
                                        color = if (res.isValid) Color(0xFFD1FAE5) else Color(0xFFFFE4E6),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = if (res.isValid) "FILE VALID" else "ERROR",
                                            color = if (res.isValid) Color(0xFF065F46) else Color(0xFFBE123C),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Proceed Action Button
                    ReferenceActionButton(
                        text = "Run Quality Analysis",
                        leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                        enabled = fileValidationResult?.isValid == true,
                        onClick = {
                            val file = selectedFile
                            if (file != null) {
                                onProceedToQuality(
                                    bmp,
                                    file,
                                    selectedDocType,
                                    userFullName.ifBlank { null },
                                    userDobYear.ifBlank { null },
                                    isSampleDoc,
                                    isKnownAltered,
                                    preloadedText
                                )
                            }
                        },
                        modifier = Modifier.testTag("proceed_quality_button")
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
