package com.example.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Booking
import com.example.data.model.Guide
import com.example.data.model.User
import com.example.data.repository.AdminRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdminViewModel : ViewModel() {
    private val adminRepository = AdminRepository()

    private val _pendingGuides = MutableStateFlow<List<Guide>>(emptyList())
    val pendingGuides: StateFlow<List<Guide>> = _pendingGuides.asStateFlow()

    private val _selectedGuide = MutableStateFlow<Guide?>(null)
    val selectedGuide: StateFlow<Guide?> = _selectedGuide.asStateFlow()

    private val _allTourists = MutableStateFlow<List<User>>(emptyList())
    val allTourists: StateFlow<List<User>> = _allTourists.asStateFlow()

    private val _stats = MutableStateFlow<Map<String, Any>>(emptyMap())
    val stats: StateFlow<Map<String, Any>> = _stats.asStateFlow()

    var isLoading by mutableStateOf(false)
    var snackbarMessage by mutableStateOf<String?>(null)

    fun fetchPendingGuides() {
        viewModelScope.launch {
            isLoading = true
            val result = adminRepository.getPendingGuides()
            result.onSuccess { _pendingGuides.value = it }
            isLoading = false
        }
    }

    fun fetchAllTourists() {
        viewModelScope.launch {
            isLoading = true
            val result = adminRepository.getAllTourists()
            result.onSuccess { _allTourists.value = it }
            isLoading = false
        }
    }

    fun fetchStats() {
        viewModelScope.launch {
            val result = adminRepository.getStats()
            result.onSuccess { _stats.value = it }
        }
    }

    fun selectGuide(guideId: String?) {
        viewModelScope.launch {
            if (guideId == null) {
                _selectedGuide.value = null
            } else {
                isLoading = true
                val result = adminRepository.getGuideById(guideId)
                result.onSuccess { _selectedGuide.value = it }
                isLoading = false
            }
        }
    }

    fun approveGuide(guideId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            val result = adminRepository.approveGuide(guideId)
            result.onSuccess {
                snackbarMessage = "Guide approved successfully."
                fetchPendingGuides()
                onSuccess()
            }
            isLoading = false
        }
    }

    fun rejectGuide(guideId: String, reason: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            if (reason.isBlank()) {
                snackbarMessage = "Please enter a rejection reason."
                return@launch
            }
            isLoading = true
            val result = adminRepository.rejectGuide(guideId, reason)
            result.onSuccess {
                snackbarMessage = "Guide application rejected."
                fetchPendingGuides()
                onSuccess()
            }
            isLoading = false
        }
    }

    fun requestMoreInfo(guideId: String, message: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            val result = adminRepository.requestMoreInfo(guideId, message)
            result.onSuccess {
                snackbarMessage = "Correction request sent to guide."
                fetchPendingGuides()
                onSuccess()
            }
            isLoading = false
        }
    }

    fun suspendUser(userId: String, suspend: Boolean) {
        viewModelScope.launch {
            adminRepository.suspendUser(userId, suspend)
            fetchAllTourists()
        }
    }

    fun suspendGuide(guideId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            val result = adminRepository.suspendGuide(guideId)
            result.onSuccess {
                snackbarMessage = "Guide has been suspended."
                fetchPendingGuides()
                onSuccess()
            }
            isLoading = false
        }
    }

    fun deleteGuide(guideId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            isLoading = true
            val result = adminRepository.deleteGuide(guideId)
            result.onSuccess {
                snackbarMessage = "Guide profile permanently deleted."
                fetchPendingGuides()
                onSuccess()
            }
            isLoading = false
        }
    }
}
