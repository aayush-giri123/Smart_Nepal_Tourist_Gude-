package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.model.Review
import com.example.ui.viewmodel.TravelViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DestinationDetailScreen(
    viewModel: TravelViewModel,
    onBack: () -> Unit,
    onNavigateToPlanner: () -> Unit,
    onNavigateToMap: () -> Unit
) {
    val destination by viewModel.selectedDestination.collectAsStateWithLifecycle()
    val reviews by viewModel.activeReviews.collectAsStateWithLifecycle()
    val user by viewModel.currentUser.collectAsStateWithLifecycle()

    var selectedFullImageUrl by remember { mutableStateOf<String?>(null) }
    var itemToNavigate by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current

    if (destination == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val dest = destination!!
    val isFav by viewModel.isFavorite(dest.id).collectAsStateWithLifecycle(initialValue = false)
    val images = dest.imageGalleryCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(viewModel.getLabel(dest.name, dest.nameNp), maxLines = 1, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleFavorite(dest.id) }) {
                        Icon(
                            imageVector = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFav) Color.Red else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Banner
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clickable { selectedFullImageUrl = images.firstOrNull() },
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AsyncImage(
                                model = images.firstOrNull(),
                                contentDescription = dest.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)))))
                            Column(modifier = Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                                Text(dest.name, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Terrain, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Elevation: ${dest.elevation}", color = Color.White, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }

                // Action Buttons
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { 
                                viewModel.mapFocusTarget = dest.latitude to dest.longitude
                                viewModel.mapSearchQuery = "" // Reset search for general destination map
                                onNavigateToMap() 
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Map, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Map", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { viewModel.prefilledPlannerDestination = dest.name; onNavigateToPlanner() },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("AI Plan", fontSize = 12.sp)
                        }
                    }
                }

                // FEATURED GALLERY
                if (images.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = viewModel.getLabel("Featured Gallery", "विशेष ग्यालरी"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(images) { imgUrl ->
                                    Card(
                                        modifier = Modifier
                                            .width(220.dp)
                                            .height(150.dp)
                                            .clickable { selectedFullImageUrl = imgUrl },
                                        shape = RoundedCornerShape(16.dp),
                                        elevation = CardDefaults.cardElevation(4.dp)
                                    ) {
                                        AsyncImage(
                                            model = imgUrl,
                                            contentDescription = "Gallery",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop,
                                            error = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.smart_nepal_icon_1782657207980)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Description
                item {
                    Column {
                        Text(
                            text = viewModel.getLabel("Description", "विवरण"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = viewModel.getLabel(dest.description, dest.descriptionNp),
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 20.sp
                        )
                    }
                }

                // AMENITIES
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = viewModel.getLabel("Nearby Amenities", "नजिकैका सेवाहरू"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        
                        AmenitySection(
                            title = "Hotels & Lodges",
                            csv = dest.hotelsCsv,
                            icon = Icons.Default.Hotel,
                            onItemClick = { itemToNavigate = it }
                        )

                        AmenitySection(
                            title = "Restaurants",
                            csv = dest.restaurantsCsv,
                            icon = Icons.Default.Restaurant,
                            onItemClick = { itemToNavigate = it }
                        )
                    }
                }

                // Reviews
                item { Text("Traveler Experiences (${reviews.size})", fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                items(reviews) { ReviewItem(it) }
                
                item { Spacer(Modifier.height(40.dp)) }
            }

            // FULL SCREEN IMAGE VIEWER
            if (selectedFullImageUrl != null) {
                Dialog(
                    onDismissRequest = { selectedFullImageUrl = null },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                        AsyncImage(
                            model = selectedFullImageUrl,
                            contentDescription = "Full Screen",
                            modifier = Modifier.fillMaxSize().align(Alignment.Center),
                            contentScale = ContentScale.Fit
                        )
                        IconButton(
                            onClick = { selectedFullImageUrl = null },
                            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(Icons.Default.Close, null, tint = Color.White)
                        }
                    }
                }
            }

            // NAVIGATION OPTIONS DIALOG
            if (itemToNavigate != null) {
                AlertDialog(
                    onDismissRequest = { itemToNavigate = null },
                    title = { Text("Go to ${itemToNavigate}", fontWeight = FontWeight.Bold) },
                    text = { Text("Choose how you want to reach this place.") },
                    confirmButton = {
                        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // INTERNAL MAP (Center on destination with query name)
                            Button(
                                onClick = { 
                                    viewModel.mapFocusTarget = dest.latitude to dest.longitude
                                    viewModel.mapSearchQuery = itemToNavigate!!
                                    onNavigateToMap()
                                    itemToNavigate = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Navigation, null)
                                Spacer(Modifier.width(8.dp))
                                Text("In-App Navigation")
                            }

                            // EXTERNAL MAPS (Google Maps, etc.)
                            Button(
                                onClick = { 
                                    val uri = Uri.parse("geo:0,0?q=${Uri.encode("${itemToNavigate}, ${dest.district}")}")
                                    val intent = Intent(Intent.ACTION_VIEW, uri).apply { setPackage("com.google.android.apps.maps") }
                                    try { context.startActivity(intent) } catch (e: Exception) { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                                    itemToNavigate = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Map, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Google Maps (External)")
                            }

                            // RIDE SHARE APPS (Yango, InDrive)
                            OutlinedButton(
                                onClick = { 
                                    val uri = Uri.parse("geo:0,0?q=${Uri.encode("${itemToNavigate}, ${dest.district}")}")
                                    val intent = Intent(Intent.ACTION_VIEW, uri)
                                    val chooser = Intent.createChooser(intent, "Book Ride (Yango / InDrive)")
                                    context.startActivity(chooser)
                                    itemToNavigate = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.LocalTaxi, null)
                                Spacer(Modifier.width(8.dp))
                                Text("Ride Share (Yango / InDrive)")
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { itemToNavigate = null }) { Text("Cancel") }
                    }
                )
            }
        }
    }
}

@Composable
fun AmenitySection(title: String, csv: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onItemClick: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        Spacer(Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(csv.split(",")) { item ->
                if (item.trim().isNotEmpty()) {
                    Surface(
                        modifier = Modifier.clickable { onItemClick(item.trim()) },
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Text(item.trim(), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun ReviewItem(review: com.example.data.model.Review) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(review.userName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Row { (1..review.rating).forEach { _ -> Icon(Icons.Default.Star, null, tint = Color(0xFFFFB000), modifier = Modifier.size(14.dp)) } }
            }
            Text(review.comment, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
