package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.Destination
import com.example.data.model.Guide
import com.example.data.model.PlaceInfo
import com.example.ui.viewmodel.TravelViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.android.gms.location.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.*
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun MapScreen(
    viewModel: TravelViewModel,
    onNavigateToGuideProfile: (Guide) -> Unit = {},
    onNavigateToBooking: (Guide) -> Unit = {},
    onNavigateToDestination: (Int) -> Unit = {},
    onNavigateToAssistant: () -> Unit = {},
    onNavigateToSos: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    // States from ViewModel
    val destinations by viewModel.allDestinations.collectAsStateWithLifecycle()
    val filteredDestinations by viewModel.filteredDestinations.collectAsStateWithLifecycle()
    val approvedGuides by viewModel.approvedGuides.collectAsStateWithLifecycle()
    val userLocation = LatLng(viewModel.userLatitude, viewModel.userLongitude)
    
    // Map State
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(userLocation, 12f)
    }
    var mapType by remember { mutableStateOf(MapType.NORMAL) }
    var showFilters by remember { mutableStateOf(false) }
    
    // Filter State
    val filterOptions = listOf("Places", "Guides", "Hotels", "Restaurants", "Hospitals", "Police", "Fuel", "Transport")
    val selectedFilters = remember { mutableStateListOf("Places", "Guides") }
    
    val categoryOptions = listOf(
        "" to "All",
        "Adventure" to "Adventure",
        "Religious" to "Religious",
        "Nature" to "Nature",
        "Historical" to "Historical"
    )
    
    // Detail State
    var selectedPlace by remember { mutableStateOf<Destination?>(null) }
    var selectedGuide by remember { mutableStateOf<Guide?>(null) }
    var selectedNearby: PlaceInfo? by remember { mutableStateOf(null) }
    
    // Navigation State
    var isNavigating by remember { mutableStateOf(false) }
    var navigationTarget by remember { mutableStateOf<LatLng?>(null) }
    val currentRoute = viewModel.currentRoute
    val routeStats = viewModel.routeStats
    
    // Bottom Sheet State
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showBottomSheet by remember { mutableStateOf(false) }

    // Permissions
    val locationPermissionState = rememberPermissionState(android.Manifest.permission.ACCESS_FINE_LOCATION)

    LaunchedEffect(viewModel.mapFocusTarget) {
        viewModel.mapFocusTarget?.let { (lat, lng) ->
            cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(LatLng(lat, lng), 15f))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                mapType = mapType,
                isMyLocationEnabled = locationPermissionState.status.isGranted,
                isTrafficEnabled = true
            ),
            uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false)
        ) {
            // 1. Tourist Places
            if (selectedFilters.contains("Places")) {
                val displayList = if (viewModel.searchQueries.isBlank() && viewModel.selectedCategory.isBlank() && 
                    viewModel.selectedProvince.isBlank() && viewModel.selectedDistrict.isBlank()) {
                    destinations // Use the full list if no active filters
                } else {
                    filteredDestinations // Use the reactive filtered list
                }
                
                displayList.forEach { dest ->
                    Marker(
                        state = rememberMarkerState(position = LatLng(dest.latitude, dest.longitude)),
                        title = dest.name,
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED),
                        onClick = {
                            selectedPlace = dest
                            selectedGuide = null
                            selectedNearby = null
                            showBottomSheet = true
                            viewModel.fetchNearbyPlaces(dest.latitude, dest.longitude)
                            false
                        }
                    )
                }
            }

            // 2. Guides
            if (selectedFilters.contains("Guides")) {
                approvedGuides.forEach { guide ->
                    Marker(
                        state = rememberMarkerState(position = LatLng(guide.latitude, guide.longitude)),
                        title = guide.fullName,
                        icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE),
                        onClick = {
                            selectedGuide = guide
                            selectedPlace = null
                            selectedNearby = null
                            showBottomSheet = true
                            false
                        }
                    )
                }
            }

            // 3. Nearby Places (Simulated for demo)
            if (selectedFilters.contains("Hotels")) {
                viewModel.nearbyHotels.forEach { place -> NearbyMarker(place, BitmapDescriptorFactory.HUE_ORANGE) { selectedNearby = it; showBottomSheet = true } }
            }
            if (selectedFilters.contains("Restaurants")) {
                viewModel.nearbyRestaurants.forEach { place -> NearbyMarker(place, BitmapDescriptorFactory.HUE_YELLOW) { selectedNearby = it; showBottomSheet = true } }
            }
            if (selectedFilters.contains("Hospitals")) {
                viewModel.nearbyHospitals.forEach { place -> NearbyMarker(place, BitmapDescriptorFactory.HUE_MAGENTA) { selectedNearby = it; showBottomSheet = true } }
            }
            if (selectedFilters.contains("Police")) {
                viewModel.nearbyPolice.forEach { place -> NearbyMarker(place, BitmapDescriptorFactory.HUE_BLUE) { selectedNearby = it; showBottomSheet = true } }
            }
            if (selectedFilters.contains("Fuel")) {
                viewModel.nearbyFuel.forEach { place -> NearbyMarker(place, 30f) { selectedNearby = it; showBottomSheet = true } }
            }
            if (selectedFilters.contains("Transport")) {
                viewModel.nearbyTransport.forEach { place -> NearbyMarker(place, 270f) { selectedNearby = it; showBottomSheet = true } }
            }

            // Route Polyline
            if (isNavigating && currentRoute.isNotEmpty()) {
                Polyline(
                    points = currentRoute,
                    color = Color(0xFF1A73E8),
                    width = 15f,
                    jointType = JointType.ROUND,
                    startCap = RoundCap(),
                    endCap = RoundCap()
                )
            }
        }

        // --- UI Overlays ---

        // Top Search & Bar
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, null, tint = Color.Gray)
                    TextField(
                        value = viewModel.mapSearchQuery,
                        onValueChange = { query ->
                            viewModel.mapSearchQuery = query
                            viewModel.searchQueries = query // Sync with global search for filtering
                            val match = destinations.find { 
                                it.name.contains(query, ignoreCase = true) || 
                                it.district.contains(query, ignoreCase = true) || 
                                it.province.contains(query, ignoreCase = true)
                            }
                            match?.let {
                                scope.launch { cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 14f)) }
                            }
                        },
                        placeholder = { Text("Search Place, District, Province...") },
                        modifier = Modifier.weight(1f),
                        colors = TextFieldDefaults.colors(focusedContainerColor = Color.Transparent, unfocusedContainerColor = Color.Transparent, focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent)
                    )
                    IconButton(onClick = { showFilters = !showFilters }) {
                        Icon(Icons.Default.Tune, null, tint = if (showFilters) MaterialTheme.colorScheme.primary else Color.Gray)
                    }
                }
            }
            
            AnimatedVisibility(visible = showFilters) {
                Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Type Filters (Places, Guides, etc)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(filterOptions) { filter ->
                            FilterChip(
                                selected = selectedFilters.contains(filter),
                                onClick = {
                                    if (selectedFilters.contains(filter)) selectedFilters.remove(filter)
                                    else selectedFilters.add(filter)
                                },
                                label = { Text(filter) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primaryContainer)
                            )
                        }
                    }
                    
                    // Category Filters (Adventure, Religious, etc)
                    if (selectedFilters.contains("Places")) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categoryOptions) { (id, label) ->
                                FilterChip(
                                    selected = viewModel.selectedCategory == id,
                                    onClick = { viewModel.selectedCategory = id },
                                    label = { Text(label) },
                                    leadingIcon = {
                                        if (viewModel.selectedCategory == id) {
                                            Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                                        }
                                    },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Right Action Buttons
        Column(
            modifier = Modifier.align(Alignment.CenterEnd).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FloatingActionButton(onClick = { 
                scope.launch { cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(userLocation, 16f)) }
            }, containerColor = Color.White, contentColor = MaterialTheme.colorScheme.primary) { Icon(Icons.Default.MyLocation, null) }
            
            FloatingActionButton(onClick = { 
                mapType = if (mapType == MapType.NORMAL) MapType.SATELLITE else MapType.NORMAL
            }, containerColor = Color.White) { Icon(Icons.Default.Layers, null) }

            FloatingActionButton(
                onClick = onNavigateToSos,
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.Warning, "Emergency SOS")
            }

            FloatingActionButton(
                onClick = onNavigateToAssistant,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ) {
                Icon(Icons.Default.SupportAgent, "Aama Guide")
            }
        }

        // SOS Menu & Overlay handled by global FAB and integrated tools

        // Route Summary Overlay
        if (isNavigating && navigationTarget != null) {
            val stats = viewModel.routeStats
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp, start = 16.dp, end = 16.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(20.dp), 
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color(0xFFE8F0FE),
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.DirectionsCar, null, tint = Color(0xFF1A73E8), modifier = Modifier.size(24.dp))
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Travel to Target", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${stats?.first ?: "..."}", 
                                fontWeight = FontWeight.Bold, 
                                color = Color(0xFF1A73E8)
                            )
                            Text(" • ", color = Color.Gray)
                            Text(
                                text = "${stats?.second ?: "Calculating..."}", 
                                color = Color.Gray
                            )
                        }
                    }
                    IconButton(
                        onClick = { isNavigating = false; navigationTarget = null; viewModel.currentRoute.clear() },
                        modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                    ) {
                        Icon(Icons.Default.Close, null, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // Bottom Sheet
        if (showBottomSheet) {
            ModalBottomSheet(
                onDismissRequest = { 
                    showBottomSheet = false
                    selectedPlace = null
                    selectedGuide = null
                    selectedNearby = null 
                    viewModel.aiMapRecommendation = null // Clear AI when closing
                },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                dragHandle = { BottomSheetDefaults.DragHandle() }
            ) {
                selectedPlace?.let { PlaceDetailContent(
                    dest = it, 
                    viewModel = viewModel, 
                    onNavigate = { 
                        navigationTarget = LatLng(it.latitude, it.longitude)
                        viewModel.calculateRoute(userLocation, navigationTarget!!)
                        isNavigating = true
                        showBottomSheet = false
                    },
                    onViewDetails = {
                        onNavigateToDestination(it.id)
                        showBottomSheet = false
                    },
                    onBookGuide = {
                        // We will try to find a guide or go to guide tab
                        onNavigateToBooking(Guide().apply { 
                            id = "placeholder"; fullName = "Nepal Local Guide" 
                        })
                    }
                )}
                selectedGuide?.let { GuideDetailContent(it, onNavigateToGuideProfile, onNavigateToBooking) }
                selectedNearby?.let { NearbyDetailContent(it) {
                    navigationTarget = LatLng(it.latitude, it.longitude)
                    viewModel.calculateRoute(userLocation, navigationTarget!!)
                    isNavigating = true
                    showBottomSheet = false
                }}
            }
        }
    }
}

@Composable
fun NearbyMarker(place: PlaceInfo, color: Float, onClick: (PlaceInfo) -> Unit) {
    val icon = when(place.type) {
        "hotel" -> BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)
        "restaurant" -> BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_YELLOW)
        "hospital" -> BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_MAGENTA)
        "police" -> BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE)
        "fuel" -> BitmapDescriptorFactory.defaultMarker(30f)
        "bus", "airport" -> BitmapDescriptorFactory.defaultMarker(270f)
        else -> BitmapDescriptorFactory.defaultMarker(color)
    }
    
    Marker(
        state = rememberMarkerState(position = LatLng(place.latitude, place.longitude)),
        title = place.name,
        icon = icon,
        onClick = { onClick(place); false }
    )
}

@Composable
fun PlaceDetailContent(
    dest: Destination, 
    viewModel: TravelViewModel, 
    onNavigate: () -> Unit,
    onViewDetails: () -> Unit,
    onBookGuide: () -> Unit // Added missing callback
) {
    val context = LocalContext.current
    val userLocation = LatLng(viewModel.userLatitude, viewModel.userLongitude)
    val destLocation = LatLng(dest.latitude, dest.longitude)
    
    val distance = remember(userLocation, destLocation) {
        val res = FloatArray(1)
        android.location.Location.distanceBetween(userLocation.latitude, userLocation.longitude, destLocation.latitude, destLocation.longitude, res)
        if (res[0] > 1000) "%.1f km".format(res[0]/1000) else "%.0f m".format(res[0])
    }

    val eta = remember(userLocation, destLocation) {
        val res = FloatArray(1)
        android.location.Location.distanceBetween(userLocation.latitude, userLocation.longitude, destLocation.latitude, destLocation.longitude, res)
        val km = res[0] / 1000
        val timeMin = (km / 35 * 60).toInt() // Assume average 35 km/h in Nepal roads
        if (timeMin < 60) "$timeMin min" else "${timeMin/60}h ${timeMin%60}m"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp)
            .verticalScroll(androidx.compose.foundation.rememberScrollState())
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            AsyncImage(
                model = dest.imageGalleryCsv.split(",").firstOrNull(),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onViewDetails() },
                contentScale = ContentScale.Crop
            )
            
            // Share Button
            IconButton(
                onClick = {
                    val text = "Check out ${dest.name} in Nepal: https://maps.google.com/?q=${dest.latitude},${dest.longitude}"
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share Place"))
                },
                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).background(Color.Black.copy(alpha = 0.4f), CircleShape)
            ) {
                Icon(Icons.Default.Share, null, tint = Color.White)
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(dest.name, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                Text("${dest.district}, ${dest.province}", color = Color.Gray, fontSize = 14.sp)
            }
            Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.clickable { onViewDetails() }) {
                Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, null, tint = Color(0xFFFFB000), modifier = Modifier.size(18.dp))
                    Text(" ${dest.averageRating}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
        
        Spacer(Modifier.height(12.dp))
        Text(dest.description, maxLines = 4, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
        
        Spacer(Modifier.height(20.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DetailBadge(Icons.Default.Route, "Dist.", distance)
            DetailBadge(Icons.Default.Schedule, "ETA", eta)
            DetailBadge(Icons.Default.Payments, "Fee", dest.entryFee)
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DetailBadge(Icons.Default.Terrain, "Elev.", dest.elevation)
            DetailBadge(Icons.Default.WbCloudy, "Weather", viewModel.weatherStatus.ifBlank { "Cloudy" })
            DetailBadge(Icons.Default.CalendarMonth, "Season", dest.bestSeason.ifBlank { "Autumn/Spring" })
        }

        Spacer(Modifier.height(28.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onViewDetails, 
                modifier = Modifier.weight(1f).height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.Visibility, null)
                Spacer(Modifier.width(8.dp))
                Text("View Details", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = onNavigate, 
                modifier = Modifier.weight(1f).height(54.dp), 
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1A73E8))
            ) {
                Icon(Icons.Default.Navigation, null)
                Spacer(Modifier.width(8.dp))
                Text("Navigate", fontWeight = FontWeight.Bold)
            }
        }
        
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = onBookGuide, 
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFA000)) // Orange
        ) {
            Icon(Icons.Default.Groups, null)
            Spacer(Modifier.width(8.dp))
            Text("Book A Guide", fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { viewModel.getAiMapRecommendation(dest.name, "My Current Location") }, 
                modifier = Modifier.weight(1f).height(54.dp), 
                shape = RoundedCornerShape(16.dp)
            ) {
                if (viewModel.isAiMapLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.AutoAwesome, null)
                    Spacer(Modifier.width(8.dp))
                    Text("AI Advice", fontWeight = FontWeight.Bold)
                }
            }
            
            val isFav by viewModel.isFavorite(dest.id).collectAsStateWithLifecycle(initialValue = false)
            IconButton(
                onClick = { viewModel.toggleFavorite(dest.id) },
                modifier = Modifier.size(54.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
            ) {
                Icon(if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (isFav) Color.Red else Color.Gray)
            }
        }
        
        AnimatedVisibility(visible = viewModel.aiMapRecommendation != null || viewModel.aiMapError != null) {
            val content = viewModel.aiMapRecommendation ?: viewModel.aiMapError
            content?.let { rec ->
                Spacer(Modifier.height(16.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (viewModel.aiMapError != null) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                    ),
                    shape = RoundedCornerShape(16.dp),
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp, 
                        color = if (viewModel.aiMapError != null) Color.Red.copy(alpha = 0.3f) 
                        else MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (viewModel.aiMapError != null) Icons.Default.ErrorOutline else Icons.Default.AutoAwesome, 
                                contentDescription = null, 
                                tint = if (viewModel.aiMapError != null) Color.Red else MaterialTheme.colorScheme.primary, 
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (viewModel.aiMapError != null) "Aama is resting" else "Aama's Advice", 
                                fontWeight = FontWeight.ExtraBold, 
                                color = if (viewModel.aiMapError != null) Color.Red else MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(rec, fontSize = 13.sp, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun GuideDetailContent(guide: Guide, onProfile: (Guide) -> Unit, onBook: (Guide) -> Unit) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = guide.profilePhotoUrl,
                contentDescription = null,
                modifier = Modifier.size(80.dp).clip(CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(guide.fullName, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(guide.category, color = MaterialTheme.colorScheme.primary)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, null, tint = Color(0xFFFFB000), modifier = Modifier.size(14.dp))
                    Text(" ${guide.rating} • ${guide.experienceYears} Years Exp.", fontSize = 12.sp)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Daily Price: Rs. ${guide.dailyPrice}", fontWeight = FontWeight.Bold)
        Text("Languages: ${guide.languagesSpoken}", fontSize = 14.sp)
        
        Spacer(Modifier.height(24.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            IconButton(onClick = { 
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${guide.phoneNumber}"))
                context.startActivity(intent)
            }, modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape)) {
                Icon(Icons.Default.Call, null, tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = { 
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${guide.email}"))
                context.startActivity(intent)
            }, modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape)) {
                Icon(Icons.Default.Email, null, tint = MaterialTheme.colorScheme.primary)
            }
            Button(onClick = { onBook(guide) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { 
                Text("Book Now") 
            }
            OutlinedButton(onClick = { onProfile(guide) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp)) { 
                Text("Profile") 
            }
        }
    }
}

@Composable
fun NearbyDetailContent(place: PlaceInfo, onNavigate: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val icon = when(place.type) {
                "hotel" -> Icons.Default.Hotel
                "restaurant" -> Icons.Default.Restaurant
                "hospital" -> Icons.Default.MedicalServices
                "police" -> Icons.Default.LocalPolice
                "fuel" -> Icons.Default.LocalGasStation
                "bus" -> Icons.Default.DirectionsBus
                "airport" -> Icons.Default.LocalAirport
                else -> Icons.Default.Place
            }
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(place.name, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
                Text(place.type.replaceFirstChar { it.uppercase() }, color = Color.Gray, style = MaterialTheme.typography.bodyMedium)
            }
        }
        
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Star, null, tint = Color(0xFFFFB000), modifier = Modifier.size(20.dp))
            Text(" ${place.rating} Rating", fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(16.dp))
            Icon(Icons.Default.LocationOn, null, tint = Color.Gray, modifier = Modifier.size(18.dp))
            Text(" Nearby", color = Color.Gray)
        }
        
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onNavigate, 
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.Navigation, null)
            Spacer(Modifier.width(12.dp))
            Text("Navigate to this location", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun DetailBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Surface(
        modifier = Modifier.width(100.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(label, fontSize = 9.sp, color = Color.Gray)
            Text(value, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
