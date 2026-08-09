package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Booking
import com.example.data.model.Guide
import com.example.data.model.User
import com.example.ui.viewmodel.BookingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingFormScreen(
    guide: Guide,
    user: User,
    bookingViewModel: com.example.ui.viewmodel.BookingViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onBack: () -> Unit,
    onBookingSuccess: () -> Unit
) {
    var destination by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf("") }
    var endDate by remember { mutableStateOf("") }
    var travelers by remember { mutableStateOf("1") }
    var note by remember { mutableStateOf("") }
    var budget by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Book ${guide.fullName}") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()), 
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Travel Plan", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            
            OutlinedTextField(
                value = destination, 
                onValueChange = { destination = it }, 
                label = { Text("Destination") },
                leadingIcon = { Icon(Icons.Default.LocationOn, null) },
                modifier = Modifier.fillMaxWidth()
            )
            
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = startDate, 
                    onValueChange = { startDate = it }, 
                    label = { Text("Start Date") },
                    leadingIcon = { Icon(Icons.Default.CalendarMonth, null) },
                    placeholder = { Text("YYYY-MM-DD") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = endDate, 
                    onValueChange = { endDate = it }, 
                    label = { Text("End Date") },
                    placeholder = { Text("YYYY-MM-DD") },
                    modifier = Modifier.weight(1f)
                )
            }
            
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = travelers, 
                    onValueChange = { travelers = it }, 
                    label = { Text("Travelers") },
                    leadingIcon = { Icon(Icons.Default.Group, null) },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = budget, 
                    onValueChange = { budget = it }, 
                    label = { Text("Estimated Budget") },
                    prefix = { Text("Rs. ") },
                    modifier = Modifier.weight(1.2f)
                )
            }

            OutlinedTextField(
                value = note, 
                onValueChange = { note = it }, 
                label = { Text("Special Requirements") },
                leadingIcon = { Icon(Icons.Default.Notes, null) },
                modifier = Modifier.fillMaxWidth(), 
                minLines = 3
            )

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = { 
                    val booking = Booking().apply {
                        this.touristId = user.id
                        this.touristName = user.name
                        this.touristPhone = user.phone
                        this.guideId = guide.id
                        this.guideName = guide.fullName
                        this.destination = destination
                        this.startDate = startDate
                        this.endDate = endDate
                        this.travelDate = startDate // Compatibility
                        this.numberOfTravelers = travelers.toIntOrNull() ?: 1
                        this.specialRequest = note
                        this.budget = budget.toDoubleOrNull() ?: 0.0
                        this.status = "PENDING"
                    }
                    bookingViewModel.requestBooking(booking, onBookingSuccess)
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Confirm Booking Request", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
