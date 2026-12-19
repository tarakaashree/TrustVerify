package com.example.ui.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.pipeline.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class VerificationUiState(
    val selectedBitmap: Bitmap? = null,
    val selectedFile: File? = null,
    val selectedDocType: SupportedDocumentType = SupportedDocumentType.DRIVERS_LICENSE,
    val userFullName: String? = null,
    val userDobYear: String? = null,
    val isSampleDoc: Boolean = false,
    val isKnownAltered: Boolean = false,
    val preloadedText: List<String> = emptyList(),
    val selfieBitmap: Bitmap? = null,
    val pipelineProgress: PipelineProgress = PipelineProgress(PipelineStage.INITIALIZING, 0f, "Ready", false),
    val verificationResult: FullVerificationResult? = null,
    val errorMessage: String? = null
)

class VerificationViewModel(
    private val coordinator: VerificationCoordinator
) : ViewModel() {

    private val _uiState = MutableStateFlow(VerificationUiState())
    val uiState: StateFlow<VerificationUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            coordinator.progress.collect { progress ->
                _uiState.value = _uiState.value.copy(pipelineProgress = progress)
            }
        }
    }

    fun setDocument(
        bitmap: Bitmap,
        file: File,
        docType: SupportedDocumentType,
        fullName: String?,
        dobYear: String?,
        isSample: Boolean,
        isAltered: Boolean,
        textList: List<String>
    ) {
        _uiState.value = _uiState.value.copy(
            selectedBitmap = bitmap,
            selectedFile = file,
            selectedDocType = docType,
            userFullName = fullName,
            userDobYear = dobYear,
            isSampleDoc = isSample,
            isKnownAltered = isAltered,
            preloadedText = textList,
            errorMessage = null
        )
    }

    fun setSelfie(bitmap: Bitmap?) {
        _uiState.value = _uiState.value.copy(selfieBitmap = bitmap)
    }

    fun runVerification(
        userId: String?,
        guestId: String?,
        onSuccess: (FullVerificationResult) -> Unit,
        onError: (String) -> Unit
    ) {
        val file = _uiState.value.selectedFile ?: return
        val bitmap = _uiState.value.selectedBitmap ?: return

        viewModelScope.launch {
            try {
                val result = coordinator.executeVerification(
                    file = file,
                    bitmap = bitmap,
                    selfieBitmap = _uiState.value.selfieBitmap,
                    userFullName = _uiState.value.userFullName,
                    userDobYear = _uiState.value.userDobYear,
                    userId = userId,
                    guestId = guestId,
                    isSampleDoc = _uiState.value.isSampleDoc,
                    isKnownAltered = _uiState.value.isKnownAltered,
                    preloadedText = _uiState.value.preloadedText
                )
                _uiState.value = _uiState.value.copy(
                    verificationResult = result,
                    errorMessage = null
                )
                onSuccess(result)
            } catch (e: Exception) {
                val msg = e.message ?: "Verification pipeline failed"
                _uiState.value = _uiState.value.copy(errorMessage = msg)
                onError(msg)
            }
        }
    }

    fun reset() {
        _uiState.value = VerificationUiState()
    }
}
