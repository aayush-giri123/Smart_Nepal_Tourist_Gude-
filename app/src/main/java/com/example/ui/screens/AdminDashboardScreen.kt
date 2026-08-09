package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.Guide
import com.example.data.model.User
import com.example.ui.viewmodel.AdminViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(viewModel: AdminViewModel, onLogout: () -> Unit) {
    val pendingGuides by viewModel.pendingGuides.collectAsStateWithLifecycle()
    val selectedGuide by viewModel.selectedGuide.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val tourists by viewModel.allTourists.collectAsStateWithLifecycle()
    val isLoading = viewModel.isLoading
    
    var currentTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        viewModel.fetchPendingGuides()
        viewModel.fetchStats()
        viewModel.fetchAllTourists()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (selectedGuide == null) "Admin Dashboard" else "Verification") },
                navigationIcon = {
                    if (selectedGuide != null) {
                        IconButton(onClick = { viewModel.selectGuide(null) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, null)
                        }
                    }
                },
                actions = {
                    if (selectedGuide == null) {
                        IconButton(onClick = onLogout) { Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Color.Red) }
                    }
                }
            )
        },
        bottomBar = {
            if (selectedGuide == null) {
                NavigationBar {
                    NavigationBarItem(selected = currentTab == 0, onClick = { currentTab = 0 }, icon = { Icon(Icons.Default.Insights, null) }, label = { Text("Stats") })
                    NavigationBarItem(selected = currentTab == 1, onClick = { currentTab = 1 }, icon = { Icon(Icons.Default.HourglassEmpty, null) }, label = { Text("Guides") })
                    NavigationBarItem(selected = currentTab == 2, onClick = { currentTab = 2 }, icon = { Icon(Icons.Default.People, null) }, label = { Text("Users") })
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (selectedGuide != null) {
                AdminGuideDetailScreen(selectedGuide!!, viewModel) { viewModel.selectGuide(null) }
            } else {
                when (currentTab) {
                    0 -> AdminStatsOverview(stats)
                    1 -> PendingGuideList(pendingGuides) { viewModel.selectGuide(it.id) }
                    2 -> TouristListScreen(tourists, viewModel)
                }
            }
            
            if (isLoading) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
fun AdminStatsOverview(stats: Map<String, Any>) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { Text("Platform Insights", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold) }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminStatCard("Tourists", stats["tourists"]?.toString() ?: "0", Icons.Default.Groups, Modifier.weight(1f))
                AdminStatCard("Bookings", stats["totalBookings"]?.toString() ?: "0", Icons.Default.EventAvailable, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminStatCard("Verified", stats["approvedGuides"]?.toString() ?: "0", Icons.Default.Verified, Modifier.weight(1f))
                AdminStatCard("Pending", stats["pendingGuides"]?.toString() ?: "0", Icons.Default.Pending, Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun AdminStatCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f))) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(Modifier.height(8.dp))
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
fun PendingGuideList(guides: List<Guide>, onReview: (Guide) -> Unit) {
    if (guides.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No pending applications", color = Color.Gray)
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(guides) { guide ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(model = guide.profilePhotoUrl, contentDescription = null, modifier = Modifier.size(56.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(guide.fullName, fontWeight = FontWeight.Bold)
                            Text("${guide.district}, ${guide.province}", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = { onReview(guide) }, shape = RoundedCornerShape(8.dp)) {
                            Text("Review")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TouristListScreen(tourists: List<User>, viewModel: AdminViewModel) {
    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Manage Tourists", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold) }
        items(tourists) { user ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(model = user.profilePicUrl, contentDescription = null, modifier = Modifier.size(48.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(user.name, fontWeight = FontWeight.Bold)
                        Text(user.email, fontSize = 11.sp, color = Color.Gray)
                    }
                    IconButton(onClick = { viewModel.suspendUser(user.id, !user.isSuspended) }) {
                        Icon(Icons.Default.Block, null, tint = if(user.isSuspended) Color.Red else Color.Gray)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminGuideDetailScreen(guide: Guide, viewModel: AdminViewModel, onBack: () -> Unit) {
    var showRejectSheet by remember { mutableStateOf(false) }
    var selectedImg by remember { mutableStateOf<String?>(null) }

    if (showRejectSheet) {
        ModalBottomSheet(onDismissRequest = { showRejectSheet = false }) {
            Column(modifier = Modifier.padding(24.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Rejection Reason", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                var reason by remember { mutableStateOf("") }
                OutlinedTextField(value = reason, onValueChange = { reason = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Enter detail...") })
                Button(onClick = { viewModel.rejectGuide(guide.id, reason) { onBack() } }, modifier = Modifier.fillMaxWidth().height(50.dp)) {
                    Text("Confirm Rejection")
                }
                Spacer(Modifier.height(40.dp))
            }
        }
    }

    if (selectedImg != null) {
        FullScreenImage(selectedImg!!) { selectedImg = null }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Submitted Documents", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminDocView("ID Front", guide.citizenshipFrontUrl) { selectedImg = it }
                AdminDocView("ID Back", guide.citizenshipBackUrl) { selectedImg = it }
            }
            AdminDocView("Guide License", guide.licensePhotoUrl) { selectedImg = it }

            if (guide.certificateUrls.isNotBlank()) {
                Text("Certificates", fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val certs = guide.certificateUrls.split(",").filter { it.isNotBlank() }
                    items(certs) { url ->
                        Card(modifier = Modifier.size(130.dp).clickable { selectedImg = url }) {
                            AsyncImage(model = url, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                }
            }

            Divider()
            AdminDetailRow("Full Name", guide.fullName)
            AdminDetailRow("Category", guide.category)
            AdminDetailRow("District", guide.district)
            AdminDetailRow("Languages", guide.languagesSpoken)
            AdminDetailRow("Experience", "${guide.experienceYears} Yrs")
            AdminDetailRow("Price", "Rs. ${guide.dailyPrice}")
            
            Text("About Guide", fontWeight = FontWeight.Bold)
            Text(guide.aboutMe, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Surface(shadowElevation = 8.dp) {
            Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(onClick = { viewModel.approveGuide(guide.id) { onBack() } }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))) {
                    Text("Approve")
                }
                Button(onClick = { showRejectSheet = true }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color.Red)) {
                    Text("Reject")
                }
            }
        }
    }
}

@Composable
fun AdminDocView(label: String, url: String, onClick: (String) -> Unit) {
    Column(modifier = Modifier.width(170.dp)) {
        Text(label, fontSize = 11.sp, color = Color.Gray)
        Card(modifier = Modifier.fillMaxWidth().height(110.dp).clickable { onClick(url) }) {
            AsyncImage(model = url, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
fun AdminDetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.Gray, fontSize = 13.sp)
        Text(value, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun FullScreenImage(url: String, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var scale by remember { mutableFloatStateOf(1f) }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AsyncImage(
                model = url, 
                contentDescription = null, 
                modifier = Modifier.fillMaxSize().graphicsLayer(scaleX = scale, scaleY = scale).pointerInput(Unit) { detectTransformGestures { _, _, zoom, _ -> scale *= zoom } }, 
                contentScale = ContentScale.Fit
            )
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(24.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape)) {
                Icon(Icons.Default.Close, null, tint = Color.White)
            }
        }
    }
}
