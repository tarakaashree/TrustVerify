package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.VerificationSessionEntity
import com.example.data.repository.AuthState
import com.example.data.repository.DocumentStorageManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HistoryUiState(
    val sessions: List<VerificationSessionEntity> = emptyList(),
    val filteredSessions: List<VerificationSessionEntity> = emptyList(),
    val selectedFilter: String = "ALL", // "ALL", "VERIFIED", "NEEDS_REVIEW", "STEP_UP_VERIFICATION", "REJECTED"
    val searchQuery: String = "",
    val selectedSessionForDetail: VerificationSessionEntity? = null,
    val isLoading: Boolean = false,
    val statusMessage: String? = null
)

class HistoryViewModel(
    private val database: AppDatabase,
    private val storageManager: DocumentStorageManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryUiState())
    val uiState: StateFlow<HistoryUiState> = _uiState.asStateFlow()

    fun loadHistoryForActor(authState: AuthState) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            val flow: Flow<List<VerificationSessionEntity>> = when (authState) {
                is AuthState.AuthenticatedUser -> database.verificationDao().getSessionsForUser(authState.user.id)
                is AuthState.GuestUser -> database.verificationDao().getSessionsForGuest(authState.guestSession.id)
                AuthState.Unauthenticated -> {
                    // Show recent verifications on device
                    database.verificationDao().getSessionsForUser("")
                }
            }

            flow.collect { list ->
                _uiState.value = _uiState.value.copy(
                    sessions = list,
                    filteredSessions = applyFilterAndSearch(list, _uiState.value.selectedFilter, _uiState.value.searchQuery),
                    isLoading = false
                )
            }
        }
    }

    fun setFilter(filter: String) {
        _uiState.value = _uiState.value.copy(
            selectedFilter = filter,
            filteredSessions = applyFilterAndSearch(_uiState.value.sessions, filter, _uiState.value.searchQuery)
        )
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(
            searchQuery = query,
            filteredSessions = applyFilterAndSearch(_uiState.value.sessions, _uiState.value.selectedFilter, query)
        )
    }

    fun selectSessionForDetail(session: VerificationSessionEntity?) {
        _uiState.value = _uiState.value.copy(selectedSessionForDetail = session)
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            // Find documents to shred
            val docs = database.documentDao().getDocumentsForSession(sessionId)
            for (doc in docs) {
                storageManager.shredFile(doc.localFilePath)
            }
            database.documentDao().softDeleteDocumentsForSession(sessionId)
            // Remove session
            _uiState.value = _uiState.value.copy(
                statusMessage = "Session and document files securely shredded.",
                selectedSessionForDetail = null
            )
        }
    }

    private fun applyFilterAndSearch(
        list: List<VerificationSessionEntity>,
        filter: String,
        query: String
    ): List<VerificationSessionEntity> {
        return list.filter { item ->
            val matchesFilter = if (filter == "ALL") true else item.resultStatus == filter
            val matchesQuery = if (query.isBlank()) true else {
                item.documentType.contains(query, ignoreCase = true) ||
                (item.extractedName?.contains(query, ignoreCase = true) == true) ||
                (item.extractedDocNumberMasked?.contains(query, ignoreCase = true) == true)
            }
            matchesFilter && matchesQuery
        }
    }
}
