package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.Booking
import com.example.ui.viewmodel.GuideViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideDashboardScreen(viewModel: GuideViewModel, onLogout: () -> Unit) {
    val guide by viewModel.currentGuide.collectAsStateWithLifecycle()
    val bookings by viewModel.bookings.collectAsStateWithLifecycle()
    
    var currentTab by remember { mutableIntStateOf(0) } // 0: Dashboard, 1: Tours, 2: Profile

    LaunchedEffect(guide) {
        guide?.let { viewModel.fetchBookings(it.id) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nepal Guide Dashboard", fontWeight = FontWeight.ExtraBold) },
                actions = {
                    IconButton(onClick = onLogout) { Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Color.Red) }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = currentTab == 0, onClick = { currentTab = 0 }, icon = { Icon(Icons.Default.Dashboard, null) }, label = { Text("Home") })
                NavigationBarItem(selected = currentTab == 1, onClick = { currentTab = 1 }, icon = { Icon(Icons.Default.Hiking, null) }, label = { Text("Tours") })
                NavigationBarItem(selected = currentTab == 2, onClick = { currentTab = 2 }, icon = { Icon(Icons.Default.Settings, null) }, label = { Text("Settings") })
            }
        }
    ) { padding ->
        if (guide == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else {
            val g = guide!!
            Box(modifier = Modifier.padding(padding).fillMaxSize()) {
                if (g.status == "approved") {
                    when (currentTab) {
                        0 -> GuideHomeOverview(g, bookings)
                        1 -> GuideToursList(bookings, viewModel)
                        2 -> GuideProfileSettings(g, viewModel)
                    }
                } else {
                    VerificationStatusView(g)
                }
            }
        }
    }
}

@Composable
fun GuideHomeOverview(guide: com.example.data.model.Guide, bookings: List<Booking>) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(model = guide.profilePhotoUrl, contentDescription = null, modifier = Modifier.size(64.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(guide.fullName, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(guide.category, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HomeStatItem("Total Tours", "${guide.toursCompleted}", Icons.Default.Public, Modifier.weight(1f))
                HomeStatItem("Platform Rating", "⭐ ${guide.rating}", Icons.Default.Star, Modifier.weight(1f))
            }
        }
        
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Wallet Balance", style = MaterialTheme.typography.labelMedium)
                    Text("Rs. ${guide.income}", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        
        item { Text("Immediate Action Required", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        val pending = bookings.filter { it.status == "PENDING" }
        if (pending.isEmpty()) {
            item { Text("No new tour requests", color = Color.Gray, fontSize = 14.sp) }
        } else {
            items(pending) { RequestSimpleCard(it) }
        }
    }
}

@Composable
fun HomeStatItem(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, null, modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
        }
    }
}

@Composable
fun RequestSimpleCard(booking: Booking) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Person, null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(booking.touristName, fontWeight = FontWeight.Bold)
                Text("Requested: ${booking.destination}", fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun GuideToursList(bookings: List<Booking>, viewModel: GuideViewModel) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("Manage Bookings", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold) }
        items(bookings) { booking ->
            GuideBookingCard(booking, viewModel)
        }
    }
}

@Composable
fun GuideBookingCard(booking: Booking, viewModel: GuideViewModel) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(booking.touristName, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Surface(color = getStatusBg(booking.status), shape = RoundedCornerShape(8.dp)) {
                    Text(booking.status, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("📍 Destination: ${booking.destination}")
            Text("📅 Timeline: ${booking.startDate} - ${booking.endDate}")
            Text("👥 Group: ${booking.numberOfTravelers} People")
            
            if (booking.status == "PENDING") {
                Row(modifier = Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { viewModel.updateBookingStatus(booking.id, "ACCEPTED") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))) { Text("Accept") }
                    OutlinedButton(onClick = { viewModel.updateBookingStatus(booking.id, "REJECTED") }, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.Red)) { Text("Reject") }
                }
            } else if (booking.status == "ACCEPTED") {
                Button(onClick = { viewModel.updateBookingStatus(booking.id, "COMPLETED") }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Icon(Icons.Default.CheckCircle, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Complete Tour")
                }
            }
        }
    }
}

@Composable
fun GuideProfileSettings(guide: com.example.data.model.Guide, viewModel: GuideViewModel) {
    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        viewModel.uploadToGallery(uris)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Profile & Preferences", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
        
        Card(modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Availability Status", fontWeight = FontWeight.Bold)
                    Text("Accept new tour requests", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                }
                Switch(checked = guide.isAvailable, onCheckedChange = { viewModel.toggleAvailability(guide.id, it) })
            }
        }

        SectionTitle("Personal Gallery")
        if (guide.galleryUrls.isNotBlank()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(guide.galleryUrls.split(",")) { url ->
                    Card(shape = RoundedCornerShape(12.dp)) {
                        AsyncImage(model = url, contentDescription = null, modifier = Modifier.size(100.dp), contentScale = ContentScale.Crop)
                    }
                }
            }
        }
        OutlinedButton(onClick = { galleryLauncher.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.AddPhotoAlternate, null)
            Spacer(Modifier.width(8.dp))
            Text("Add Photos to Gallery")
        }

        Divider()
        Text("Professional Info", fontWeight = FontWeight.Bold)
        GuideDetailInfoRow("Daily Price", "Rs. ${guide.dailyPrice}")
        GuideDetailInfoRow("Experience", "${guide.experienceYears} Years")
        
        Button(onClick = { /* navigate to edit profile full form */ }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("Edit Detailed Profile")
        }
        
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
fun GuideDetailInfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.Gray, fontSize = 13.sp)
        Text(value, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun SectionTitle(title: String) {
    Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp))
}

@Composable
fun VerificationStatusView(guide: com.example.data.model.Guide) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(40.dp)) {
            Icon(Icons.Default.HourglassEmpty, null, modifier = Modifier.size(80.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(24.dp))
            Text("Review in Progress", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Spacer(Modifier.height(8.dp))
            Text("Your documents are under verification by the Smart Nepal admin team. We will notify you via email once approved.", textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = Color.Gray)
        }
    }
}

fun getStatusBg(status: String): Color {
    return when(status) {
        "PENDING" -> Color(0xFFFFA500)
        "ACCEPTED" -> Color(0xFF4CAF50)
        "COMPLETED" -> Color(0xFF2196F3)
        else -> Color.Red
    }
}
