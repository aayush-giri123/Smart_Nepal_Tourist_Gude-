package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Booking
import com.example.data.model.Guide
import com.example.data.model.GuideReview
import com.example.data.repository.BookingRepository
import com.example.data.repository.GuideRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class GuideUiState(
    var fullName: String = "",
    var dob: String = "",
    var gender: String = "Male",
    var phoneNumber: String = "",
    var email: String = "",
    var province: String = "",
    var district: String = "",
    var municipality: String = "",
    var ward: String = "",
    var address: String = "",
    var citizenshipNumber: String = "",
    var licenseNumber: String = "",
    var languagesSpoken: String = "",
    var experienceYears: String = "0",
    var category: String = "Trekking Guide",
    var dailyPrice: String = "0.0",
    var aboutMe: String = "",
    var emergencyContact: String = ""
)

class GuideViewModel(application: Application) : AndroidViewModel(application) {
    private val guideRepository = GuideRepository(application)
    private val bookingRepository = BookingRepository()

    var guideSignUpState by mutableStateOf(GuideUiState())
    var isLoading by mutableStateOf(false)
    var errorMsg by mutableStateOf<String?>(null)

    val currentGuide: StateFlow<Guide?> = guideRepository.currentGuide

    private val _bookings = MutableStateFlow<List<Booking>>(emptyList())
    val bookings: StateFlow<List<Booking>> = _bookings.asStateFlow()

    private val _reviews = MutableStateFlow<List<GuideReview>>(emptyList())
    val reviews: StateFlow<List<GuideReview>> = _reviews.asStateFlow()

    fun registerGuide(
        password: String, 
        profileUri: Uri?,
        coverUri: Uri?,
        citizenshipFrontUri: Uri, 
        citizenshipBackUri: Uri, 
        licenseUri: Uri?,
        certificateUris: List<Uri> = emptyList(),
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            isLoading = true
            val guide = Guide().apply {
                fullName = guideSignUpState.fullName
                dob = guideSignUpState.dob
                gender = guideSignUpState.gender
                phoneNumber = guideSignUpState.phoneNumber
                email = guideSignUpState.email
                province = guideSignUpState.province
                district = guideSignUpState.district
                municipality = guideSignUpState.municipality
                ward = guideSignUpState.ward
                address = guideSignUpState.address
                citizenshipNumber = guideSignUpState.citizenshipNumber
                licenseNumber = guideSignUpState.licenseNumber
                languagesSpoken = guideSignUpState.languagesSpoken
                experienceYears = guideSignUpState.experienceYears.toIntOrNull() ?: 0
                category = guideSignUpState.category
                dailyPrice = guideSignUpState.dailyPrice.toDoubleOrNull() ?: 0.0
                aboutMe = guideSignUpState.aboutMe
                emergencyContact = guideSignUpState.emergencyContact
            }
            val result = guideRepository.registerGuide(
                guide, password, profileUri, coverUri, citizenshipFrontUri, citizenshipBackUri, licenseUri, certificateUris
            )
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { errorMsg = it.localizedMessage }
            )
            isLoading = false
        }
    }

    fun loginGuide(email: String, passwordHash: String, onSuccess: (Guide) -> Unit) {
        viewModelScope.launch {
            isLoading = true
            errorMsg = null
            val result = guideRepository.loginGuide(email, passwordHash)
            result.fold(
                onSuccess = { guide ->
                    fetchBookings(guide.id)
                    fetchReviews(guide.id)
                    onSuccess(guide)
                },
                onFailure = { errorMsg = it.localizedMessage }
            )
            isLoading = false
        }
    }

    fun fetchBookings(guideId: String) {
        viewModelScope.launch {
            val result = bookingRepository.getBookingsForGuide(guideId)
            result.onSuccess { _bookings.value = it }
        }
    }

    fun fetchReviews(guideId: String) {
        viewModelScope.launch {
            val result = guideRepository.getGuideReviews(guideId)
            result.onSuccess { _reviews.value = it }
        }
    }

    fun toggleAvailability(guideId: String, available: Boolean) {
        viewModelScope.launch {
            guideRepository.updateAvailability(guideId, available)
        }
    }

    fun updateBookingStatus(bookingId: String, status: String) {
        viewModelScope.launch {
            val result = bookingRepository.updateBookingStatus(bookingId, status)
            result.onSuccess { 
                currentGuide.value?.let { fetchBookings(it.id) }
            }
        }
    }

    fun uploadToGallery(uris: List<Uri>) {
        viewModelScope.launch {
            val guide = currentGuide.value ?: return@launch
            isLoading = true
            guideRepository.updateGallery(guide.id, uris)
            isLoading = false
        }
    }

    suspend fun getAllGuides(): Result<List<Guide>> {
        return guideRepository.getApprovedGuides()
    }
}
