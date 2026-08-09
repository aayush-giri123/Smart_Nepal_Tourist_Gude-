package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Booking
import com.example.data.repository.BookingRepository
import kotlinx.coroutines.launch

class BookingViewModel : ViewModel() {
    private val bookingRepository = BookingRepository()

    fun requestBooking(booking: Booking, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val result = bookingRepository.createBooking(booking)
            result.onSuccess { onSuccess() }
        }
    }
}
