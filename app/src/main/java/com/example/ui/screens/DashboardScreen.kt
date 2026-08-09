package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.Destination
import com.example.data.model.Festival
import com.example.data.model.TravelTip
import com.example.ui.viewmodel.TravelViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: TravelViewModel,
    onNavigateToDestination: (Int) -> Unit,
    onNavigateToAllDestinations: () -> Unit,
    onNavigateToAssistant: () -> Unit,
    onNavigateToSos: () -> Unit
) {
    val destinations by viewModel.filteredDestinations.collectAsStateWithLifecycle()
    val festivals by viewModel.allFestivals.collectAsStateWithLifecycle()
    val tips by viewModel.allTips.collectAsStateWithLifecycle()
    val user by viewModel.currentUser.collectAsStateWithLifecycle()

    var showFilters by remember { mutableStateOf(false) }

    val categories = listOf(
        "" to "All 🗺️",
        "Adventure" to "Adventure 🧗",
        "Nature" to "Nature 🌿",
        "Religious" to "Religious 🕉️",
        "Historical" to "Historical 🏰",
        "Popular" to "Popular 🔥"
    )

    val provinces = listOf(
        "" to "All Provinces",
        "Koshi Province" to "Koshi",
        "Madhesh Province" to "Madhesh",
        "Bagmati Province" to "Bagmati",
        "Gandaki Province" to "Gandaki",
        "Lumbini Province" to "Lumbini",
        "Karnali Province" to "Karnali",
        "Sudurpashchim Province" to "Sudurpashchim"
    )

    val districts = listOf(
        "" to "All Districts",
        "Kaski" to "Kaski",
        "Kathmandu" to "Kathmandu",
        "Lalitpur" to "Lalitpur",
        "Gorkha" to "Gorkha",
        "Dolpa" to "Dolpa",
        "Humla" to "Humla",
        "Jumla" to "Jumla",
        "Mugu" to "Mugu",
        "Surkhet" to "Surkhet",
        "Dailekh" to "Dailekh",
        "Jajarkot" to "Jajarkot",
        "Kalikot" to "Kalikot",
        "Salyan" to "Salyan",
        "Rukum West" to "Rukum West",
        "Jhapa" to "Jhapa",
        "Ilam" to "Ilam",
        "Mustang" to "Mustang",
        "Manang" to "Manang",
        "Solukhumbu" to "Solukhumbu",
        "Bara" to "Bara",
        "Dang" to "Dang"
    )

    val sortOptions = listOf(
        "name" to "Name",
        "rating" to "Highest Rating"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = viewModel.getLabel("Smart Nepal Guide", "स्मार्ट नेपाल गाइड"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        user?.let {
                            Text(
                                text = "${viewModel.getLabel("Namaste, ", "नमस्ते, ")} ${it.name} (⭐ ${it.points} ${viewModel.getLabel("Points", "अङ्क")})",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.isNepaliLanguage = !viewModel.isNepaliLanguage }) {
                        Icon(Icons.Default.Language, "Language", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = viewModel.searchQueries,
                        onValueChange = { viewModel.searchQueries = it },
                        modifier = Modifier.weight(1f),
                        placeholder = { Text(viewModel.getLabel("Search Mount Everest, Pokhara...", "खोज्नुहोस् सगरमाथा, पोखरा...")) },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    FilledIconButton(
                        onClick = { showFilters = !showFilters },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Icon(if (showFilters) Icons.Default.FilterAltOff else Icons.Default.FilterAlt, "Filters")
                    }
                }
            }

            if (showFilters) {
                item {
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(viewModel.getLabel("Sort By", "क्रमबद्ध गर्नुहोस्"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                sortOptions.forEach { (id, label) ->
                                    FilterChip(
                                        selected = viewModel.sortBy == id,
                                        onClick = { viewModel.sortBy = id },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(viewModel.getLabel("Filter by Province", "प्रदेश अनुसार"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(provinces) { (id, label) ->
                                    FilterChip(
                                        selected = viewModel.selectedProvince == id,
                                        onClick = { viewModel.selectedProvince = id },
                                        label = { Text(label) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(viewModel.getLabel("Filter by District", "जिल्ला अनुसार"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(districts) { (id, label) ->
                                    FilterChip(
                                        selected = viewModel.selectedDistrict == id,
                                        onClick = { viewModel.selectedDistrict = id },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Column {
                    Text(viewModel.getLabel("Must Visit Places", "हेर्नैपर्ने ठाउँहरू"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(categories) { (id, label) ->
                            Button(
                                onClick = { viewModel.selectedCategory = id },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (viewModel.selectedCategory == id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (viewModel.selectedCategory == id) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) { Text(label) }
                        }
                    }
                }
            }

            item {
                val activeAlert = when (viewModel.selectedProvince) {
                    "Gandaki Province" -> viewModel.weatherAlerts[0]
                    "Bagmati Province" -> viewModel.weatherAlerts[1]
                    else -> viewModel.weatherAlerts[2]
                }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WbCloudy, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(viewModel.getLabel("Climate Alert", "मौसम चेतावनी"), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.tertiary)
                            Text(activeAlert, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            item {
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(viewModel.getLabel("Destinations", "गन्तव्यहरू"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        TextButton(onClick = onNavigateToAllDestinations) { Text(viewModel.getLabel("See All", "सबै हेर्नुहोस्")) }
                    }
                    if (destinations.isEmpty()) {
                        Text("No matches found", modifier = Modifier.padding(16.dp))
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            items(destinations) { dest ->
                                DestinationCard(destination = dest, viewModel = viewModel, onCardClick = { onNavigateToDestination(dest.id) })
                            }
                        }
                    }
                }
            }

            item {
                Column {
                    Text(viewModel.getLabel("Nepal Festivals", "नेपालका चाडपर्वहरू"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(festivals) { festival ->
                            FestivalCard(festival = festival, viewModel = viewModel)
                        }
                    }
                }
            }

            item {
                Column {
                    Text(viewModel.getLabel("Essential Tips", "आवश्यक सुझावहरू"), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        tips.forEach { tip ->
                            TipCard(tip = tip, viewModel = viewModel)
                        }
                    }
                }
            }
            
            item { Spacer(Modifier.height(40.dp)) }
        }
    }
}

@Composable
fun DestinationCard(destination: Destination, viewModel: TravelViewModel, onCardClick: () -> Unit) {
    val isFav by viewModel.isFavorite(destination.id).collectAsStateWithLifecycle(initialValue = false)
    Card(
        modifier = Modifier.width(260.dp).height(200.dp).clip(RoundedCornerShape(20.dp)).clickable { onCardClick() },
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = destination.imageGalleryCsv.split(",").firstOrNull(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)))))
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(8.dp)) {
                        Text(destination.category, color = Color.White, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                    }
                    IconButton(onClick = { viewModel.toggleFavorite(destination.id) }) {
                        Icon(if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (isFav) Color.Red else Color.White)
                    }
                }
                Column {
                    Text(viewModel.getLabel(destination.name, destination.nameNp), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("${destination.district}, Nepal", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun FestivalCard(festival: Festival, viewModel: TravelViewModel) {
    Card(modifier = Modifier.width(280.dp), shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(festival.date, color = MaterialTheme.colorScheme.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(viewModel.getLabel(festival.name, festival.nameNp), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(viewModel.getLabel(festival.description, festival.descriptionNp), fontSize = 11.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun TipCard(tip: TravelTip, viewModel: TravelViewModel) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lightbulb, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(viewModel.getLabel(tip.title, tip.titleNp), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(viewModel.getLabel(tip.content, tip.contentNp), fontSize = 11.sp)
            }
        }
    }
}
