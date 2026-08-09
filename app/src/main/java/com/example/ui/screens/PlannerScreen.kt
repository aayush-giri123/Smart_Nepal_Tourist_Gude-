package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiTravelPlan
import com.example.data.model.DayPlan
import com.example.ui.viewmodel.TravelViewModel

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.Warning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(viewModel: TravelViewModel) {
    val plan = viewModel.aiTravelPlan

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Smart AI Planner", fontWeight = FontWeight.ExtraBold) },
                navigationIcon = {
                    if (plan != null) {
                        IconButton(onClick = { viewModel.aiTravelPlan = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Reset")
                        }
                    }
                },
                actions = {
                    if (plan != null) {
                        IconButton(onClick = { /* Share functionality */ }) {
                            Icon(Icons.Default.Share, "Share")
                        }
                        IconButton(onClick = { viewModel.aiTravelPlan = null }) {
                            Icon(Icons.Default.Refresh, "Regenerate")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (plan == null) {
                TravelPlanForm(viewModel)
            } else {
                TravelPlanResult(plan, viewModel, onRegenerate = { viewModel.aiTravelPlan = null })
            }

            if (viewModel.aiLoading) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(28.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(strokeWidth = 4.dp)
                            Spacer(Modifier.height(20.dp))
                            Text("Aama is planning your trip...", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Text("Analyzing interests and budget", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }

            // Error Display
            viewModel.generatorError?.let { error ->
                AlertDialog(
                    onDismissRequest = { viewModel.generatorError = null },
                    title = { 
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(8.dp))
                            Text("Aama is resting") 
                        }
                    },
                    text = { 
                        Text(
                            text = if (error.contains("{") || error.contains("Error")) 
                                "Aama AI is temporarily busy. Please try again." 
                            else error,
                            style = MaterialTheme.typography.bodyMedium
                        ) 
                    },
                    confirmButton = {
                        TextButton(onClick = { viewModel.generatorError = null }) {
                            Text("OK", fontWeight = FontWeight.Bold)
                        }
                    },
                    shape = RoundedCornerShape(28.dp),
                    containerColor = MaterialTheme.colorScheme.surface
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TravelPlanForm(viewModel: TravelViewModel) {
    var currentLocation by remember { mutableStateOf("Kathmandu") }
    var destination by remember { mutableStateOf(viewModel.prefilledPlannerDestination) }

    LaunchedEffect(viewModel.prefilledPlannerDestination) {
        if (viewModel.prefilledPlannerDestination.isNotEmpty()) {
            destination = viewModel.prefilledPlannerDestination
            viewModel.resetPlannerPrefill()
        }
    }
    var budget by remember { mutableStateOf("50000") }
    var days by remember { mutableStateOf("4") }
    var travelers by remember { mutableStateOf("2") }
    
    val travelTypes = listOf("Solo", "Couple", "Family", "Friends")
    var selectedType by remember { mutableStateOf(travelTypes[0]) }

    val interestOptions = listOf("Nature", "Trekking", "Adventure", "Historical", "Religious", "Wildlife", "Food", "Photography", "Luxury")
    val selectedInterests = remember { mutableStateListOf<String>() }

    val transportOptions = listOf("Bus", "Car", "Bike", "Flight")
    var selectedTransport by remember { mutableStateOf(transportOptions[0]) }

    val hotelPrefs = listOf("Budget", "Standard", "Luxury")
    var selectedHotelPref by remember { mutableStateOf(hotelPrefs[1]) }

    val languages = listOf("English", "Nepali")
    var language by remember { mutableStateOf(languages[0]) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Where to next?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                
                OutlinedTextField(
                    value = destination, 
                    onValueChange = { destination = it }, 
                    label = { Text("Destination") },
                    placeholder = { Text("e.g. Pokhara, Everest Base Camp") },
                    leadingIcon = { Icon(Icons.Default.LocationOn, null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                
                OutlinedTextField(
                    value = currentLocation, 
                    onValueChange = { currentLocation = it }, 
                    label = { Text("Starting From") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        IconButton(onClick = { currentLocation = "My Location (${viewModel.userLatitude.toString().take(5)}, ${viewModel.userLongitude.toString().take(5)})" }) {
                            Icon(Icons.Default.MyLocation, "Get GPS Location", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(value = days, onValueChange = { days = it }, label = { Text("Days") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp))
            OutlinedTextField(value = budget, onValueChange = { budget = it }, label = { Text("Budget (NPR)") }, modifier = Modifier.weight(1.5f), shape = RoundedCornerShape(12.dp))
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Preferred Language", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                languages.forEach { lang ->
                    FilterChip(
                        selected = language == lang,
                        onClick = { language = lang },
                        label = { Text(lang) }
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Travel Group", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                travelTypes.forEach { type ->
                    FilterChip(
                        selected = selectedType == type,
                        onClick = { selectedType = type },
                        label = { Text(type) },
                        leadingIcon = if (selectedType == type) { { Icon(Icons.Default.Check, null, Modifier.size(16.dp)) } } else null
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Your Interests", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                interestOptions.forEach { interest ->
                    FilterChip(
                        selected = selectedInterests.contains(interest),
                        onClick = { 
                            if (selectedInterests.contains(interest)) selectedInterests.remove(interest)
                            else selectedInterests.add(interest)
                        },
                        label = { Text(interest) }
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Transport", fontWeight = FontWeight.Bold)
                transportOptions.forEach { t ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { selectedTransport = t }) {
                        RadioButton(selected = selectedTransport == t, onClick = { selectedTransport = t })
                        Text(t, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Accommodation", fontWeight = FontWeight.Bold)
                hotelPrefs.forEach { h ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { selectedHotelPref = h }) {
                        RadioButton(selected = selectedHotelPref == h, onClick = { selectedHotelPref = h })
                        Text(h, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        Button(
            onClick = { 
                viewModel.generateTravelPlan(
                    currentLocation, destination, budget, days.toIntOrNull() ?: 3, 
                    selectedType, selectedInterests.joinToString(", "), 
                    selectedTransport, selectedHotelPref, language
                ) 
            },
            modifier = Modifier.fillMaxWidth().height(64.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.AutoAwesome, null)
            Spacer(Modifier.width(12.dp))
            Text("Generate Itinerary", style = MaterialTheme.typography.titleMedium)
        }
        
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun TravelPlanResult(plan: AiTravelPlan, viewModel: TravelViewModel, onRegenerate: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = plan.tripTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(Icons.Default.AutoAwesome, null, tint = Color.White.copy(alpha = 0.7f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = plan.shortSummary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.9f),
                        lineHeight = 20.sp
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BudgetInfoCard("Total Budget", plan.estimatedBudget, Icons.Default.Payments, Modifier.weight(1f))
                BudgetInfoCard("Daily Cost", plan.estimatedDailyCost, Icons.Default.LocalActivity, Modifier.weight(1f))
            }
        }

        item {
            InfoChipCard("Best Time to Visit", plan.bestVisitingTime, Icons.Default.WbSunny)
        }

        item {
            Text("Itinerary Timeline", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
        }

        items(plan.itinerary) { dayPlan ->
            ExpandableDayCard(dayPlan)
        }

        item {
            RecommendationsSection("Where to Stay", plan.suggestedHotels, Icons.Default.Hotel)
        }

        item {
            RecommendationsSection("Where to Eat", plan.suggestedRestaurants, Icons.Default.Restaurant)
        }

        item {
            RecommendationsSection(
                title = "Must Visit", 
                items = plan.nearbyAttractions, 
                icon = Icons.Default.Star,
                onItemClick = { viewModel.navigateToDestinationByName(it) }
            )
        }

        item {
            ChecklistSection("Packing List", plan.packingList)
        }

        item {
            TextListSection("Travel Tips", plan.travelTips, Icons.Default.TipsAndUpdates, MaterialTheme.colorScheme.tertiaryContainer)
        }

        if (plan.culturalEtiquette.isNotEmpty()) {
            item {
                TextListSection("Cultural Etiquette", plan.culturalEtiquette, Icons.Default.Favorite, MaterialTheme.colorScheme.secondaryContainer)
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text("Safety & Emergency", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                    Text(plan.emergencyContacts, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        
        item {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { /* Save functionality */ }, 
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    shape = RoundedCornerShape(16.dp)
                ) { 
                    Icon(Icons.Default.Save, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save Itinerary") 
                }
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { /* Share */ }, 
                        modifier = Modifier.weight(1f).height(56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) { 
                        Icon(Icons.Default.Share, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Share") 
                    }
                    
                    OutlinedButton(
                        onClick = onRegenerate,
                        modifier = Modifier.weight(1f).height(56.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) { 
                        Icon(Icons.Default.Refresh, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Regenerate") 
                    }
                }
            }
        }
        
        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
fun BudgetInfoCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(20.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.outline)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun InfoChipCard(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall)
                Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun ExpandableDayCard(dayPlan: DayPlan) {
    var expanded by remember { mutableStateOf(dayPlan.day == 1) }
    
    Card(
        modifier = Modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(24.dp),
        onClick = { expanded = !expanded }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("${dayPlan.day}", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Text(dayPlan.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Icon(if (expanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown, null)
            }

            if (expanded) {
                Spacer(Modifier.height(16.dp))
                dayPlan.activities.forEach { activity ->
                    Row(modifier = Modifier.padding(bottom = 12.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(36.dp)) {
                            Box(modifier = Modifier.size(10.dp).background(MaterialTheme.colorScheme.secondary, CircleShape))
                            Box(modifier = Modifier.width(2.dp).height(60.dp).background(MaterialTheme.colorScheme.outlineVariant))
                        }
                        Column {
                            Text(activity.time, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
                            Text(activity.activity, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(activity.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecommendationsSection(title: String, items: List<String>, icon: androidx.compose.ui.graphics.vector.ImageVector, onItemClick: (String) -> Unit = {}) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            items(items) { itemText ->
                Card(
                    modifier = Modifier.width(200.dp).clickable { onItemClick(itemText) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = itemText,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
fun ChecklistSection(title: String, items: List<String>) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(8.dp)) {
                items.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                        Checkbox(checked = false, onCheckedChange = {})
                        Text(item, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun TextListSection(title: String, items: List<String>, icon: androidx.compose.ui.graphics.vector.ImageVector, containerColor: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
            items.forEach { item ->
                Text("• $item", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 2.dp))
            }
        }
    }
}
