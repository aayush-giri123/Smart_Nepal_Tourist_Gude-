package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import coil.compose.AsyncImage
import com.example.data.model.Guide
import com.example.ui.viewmodel.GuideViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BrowseGuidesScreen(
    viewModel: GuideViewModel,
    onBookGuide: (Guide) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedProvince by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("") }
    
    val provinces = listOf("Bagmati", "Gandaki", "Lumbini", "Koshi", "Madhesh", "Karnali", "Sudurpashchim")
    val categories = listOf("Trekking Guide", "City Guide", "Cultural Guide", "Adventure Guide", "Wildlife Guide")

    val guidesList = remember { mutableStateListOf<Guide>() }
    var isLoading by remember { mutableStateOf(true) }

    val filteredGuides = guidesList.filter { 
        (searchQuery.isEmpty() || it.fullName.contains(searchQuery, ignoreCase = true) || it.district.contains(searchQuery, ignoreCase = true)) &&
        (selectedProvince.isEmpty() || it.province.contains(selectedProvince, ignoreCase = true)) &&
        (selectedCategory.isEmpty() || it.category == selectedCategory)
    }

    LaunchedEffect(Unit) {
        viewModel.getAllGuides().onSuccess {
            guidesList.clear()
            guidesList.addAll(it)
        }
        isLoading = false
    }

    Scaffold(
        topBar = { 
            TopAppBar(
                title = { Text("Nepal Local Guides", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            ) 
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search by name or district...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant)
            )

            // Filters
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedProvince.isEmpty() && selectedCategory.isEmpty(),
                    onClick = { selectedProvince = ""; selectedCategory = "" },
                    label = { Text("All") }
                )
                
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) "" else cat },
                        label = { Text(cat) }
                    )
                }
            }

            if (isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (filteredGuides.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No guides found matches your filters", color = Color.Gray)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(filteredGuides) { guide ->
                        GuideListItem(guide, onBookGuide)
                    }
                }
            }
        }
    }
}

@Composable
fun GuideListItem(guide: Guide, onBook: (Guide) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onBook(guide) },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = guide.profilePhotoUrl,
                    contentDescription = null,
                    modifier = Modifier.size(60.dp).clip(CircleShape),
                    contentScale = ContentScale.Crop,
                    placeholder = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.smart_nepal_icon_1782657207980)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(guide.fullName, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.Verified, null, tint = Color(0xFF2196F3), modifier = Modifier.size(16.dp))
                    }
                    Text(guide.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                    Text("📍 ${guide.district}, ${guide.province}", fontSize = 11.sp, color = Color.Gray)
                }
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(8.dp)) {
                    Row(modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Verified, null, tint = Color(0xFF2196F3), modifier = Modifier.size(14.dp))
                        Text(" ${guide.rating} (${guide.toursCompleted} Tours)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
            
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("Price", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    Text("Rs. ${guide.dailyPrice}/day", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Experience", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                        Text("${guide.experienceYears} Years", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = { onBook(guide) },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Profile")
                    }
                }
            }
        }
    }
}
