package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.TravelViewModel

data class ChecklistItem(val name: String, val category: String, var isChecked: Boolean = false)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChecklistScreen(
    viewModel: TravelViewModel,
    onBack: () -> Unit
) {
    val destination by viewModel.selectedDestination.collectAsState()
    
    // Auto-generate items based on elevation
    val baseItems = listOf(
        ChecklistItem("Water Bottle", "Essentials"),
        ChecklistItem("Power Bank", "Electronics"),
        ChecklistItem("First Aid Kit", "Health"),
        ChecklistItem("Sunscreen", "Personal Care"),
        ChecklistItem("Comfortable Shoes", "Clothing")
    )
    
    val elevation = destination?.elevation?.filter { it.isDigit() }?.toIntOrNull() ?: 0
    
    val highAltitudeItems = if (elevation > 3000) {
        listOf(
            ChecklistItem("Down Jacket", "High Altitude"),
            ChecklistItem("Oxygen Cylinder", "Safety"),
            ChecklistItem("Heavy Trekking Boots", "Clothing"),
            ChecklistItem("Gloves & Woolen Hat", "Clothing"),
            ChecklistItem("Altitude Sickness Meds", "Health")
        )
    } else emptyList()

    val cityItems = if (elevation < 2000) {
        listOf(
            ChecklistItem("Light Cotton Clothes", "Clothing"),
            ChecklistItem("Cap / Hat", "Clothing"),
            ChecklistItem("City Map / App", "Essentials")
        )
    } else emptyList()

    var items by remember { mutableStateOf((baseItems + highAltitudeItems + cityItems).distinctBy { it.name }) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(viewModel.getLabel("Travel Checklist", "भ्रमण चेकलिस्ट"), fontWeight = FontWeight.Bold)
                        destination?.let { 
                            Text("For ${it.name} (${it.elevation})", style = MaterialTheme.typography.bodySmall) 
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val categorized = items.groupBy { it.category }
            
            categorized.forEach { (category, catItems) ->
                item {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                
                items(catItems) { item ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (item.isChecked) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) 
                                           else MaterialTheme.colorScheme.surface
                        ),
                        onClick = {
                            items = items.map { 
                                if (it.name == item.name) it.copy(isChecked = !it.isChecked) else it 
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.isChecked,
                                onCheckedChange = { checked ->
                                    items = items.map { 
                                        if (it.name == item.name) it.copy(isChecked = checked) else it 
                                    }
                                }
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (item.isChecked) Color.Gray else Color.Unspecified
                            )
                            if (item.isChecked) {
                                Spacer(Modifier.weight(1f))
                                Icon(Icons.Default.Check, null, tint = Color.Green)
                            }
                        }
                    }
                }
            }
            
            item {
                Spacer(Modifier.height(40.dp))
                if (items.all { it.isChecked }) {
                    Text(
                        "🎉 You're all set for your trip!",
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
