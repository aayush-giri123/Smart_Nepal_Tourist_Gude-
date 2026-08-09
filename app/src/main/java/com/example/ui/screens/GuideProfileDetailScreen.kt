package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Guide
import com.example.data.model.GuideReview

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideProfileDetailScreen(
    guide: Guide,
    reviews: List<GuideReview>,
    onBack: () -> Unit,
    onBook: () -> Unit
) {
    val context = LocalContext.current
    val galleryUrls = guide.galleryUrls.split(",").filter { it.isNotBlank() }

    Scaffold(
        bottomBar = {
            Surface(shadowElevation = 8.dp, tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onBook,
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.EventAvailable, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Book Guide", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Box(modifier = Modifier.height(260.dp)) {
                    AsyncImage(
                        model = guide.coverPhotoUrl.ifBlank { "https://images.unsplash.com/photo-1544735038-359d9e7a9847" },
                        contentDescription = null,
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentScale = ContentScale.Crop
                    )
                    
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.padding(16.dp).background(Color.Black.copy(alpha = 0.4f), CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White)
                    }

                    Surface(
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
                        shape = CircleShape,
                        shadowElevation = 4.dp,
                        border = androidx.compose.foundation.BorderStroke(4.dp, Color.White)
                    ) {
                        AsyncImage(
                            model = guide.profilePhotoUrl,
                            contentDescription = null,
                            modifier = Modifier.size(100.dp).clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(guide.fullName, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Verified, null, tint = Color(0xFF2196F3), modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Verified Professional", color = Color.Gray, fontSize = 13.sp)
                    }
                    
                    Spacer(Modifier.height(16.dp))
                    
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        GuideQuickContact(Icons.Default.Call, "Call") {
                            try {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${guide.phoneNumber}"))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                android.widget.Toast.makeText(context, "Cannot open dialer", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                        GuideQuickContact(Icons.Default.Email, "Email") {
                            try {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:${guide.email}")
                                    putExtra(Intent.EXTRA_SUBJECT, "Inquiry about Guide Services")
                                }
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                android.widget.Toast.makeText(context, "No email app found", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                        GuideQuickContact(Icons.Default.Chat, "WhatsApp") {
                            try {
                                // Format number for WhatsApp. 
                                // In Nepal, start with 977 if not present.
                                var cleanNumber = guide.phoneNumber.filter { it.isDigit() }
                                if (!cleanNumber.startsWith("977") && cleanNumber.length == 10) {
                                    cleanNumber = "977$cleanNumber"
                                }
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleanNumber"))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                android.widget.Toast.makeText(context, "WhatsApp not installed", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }

            item {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }

            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("About Guide", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text(guide.aboutMe, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    
                    GuideInfoItem(Icons.Default.WorkHistory, "Experience", "${guide.experienceYears} Years")
                    GuideInfoItem(Icons.Default.Language, "Languages", guide.languagesSpoken)
                    GuideInfoItem(Icons.Default.LocationOn, "Location", "${guide.district}, ${guide.province}")
                    GuideInfoItem(Icons.Default.CardMembership, "License No", guide.licenseNumber)
                    GuideInfoItem(Icons.Default.Payments, "Daily Price", "Rs. ${guide.dailyPrice}")
                }
            }

            if (galleryUrls.isNotEmpty()) {
                item {
                    Text("Gallery", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 20.dp))
                    LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(galleryUrls) { url ->
                            Card(shape = RoundedCornerShape(12.dp)) {
                                AsyncImage(model = url, contentDescription = null, modifier = Modifier.size(140.dp), contentScale = ContentScale.Crop)
                            }
                        }
                    }
                }
            }

            item {
                Text("Reviews & Ratings", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 20.dp))
            }
            
            if (reviews.isEmpty()) {
                item { Text("No reviews yet", modifier = Modifier.padding(horizontal = 20.dp), color = Color.Gray) }
            } else {
                items(reviews) { review ->
                    GuideReviewItem(review)
                }
            }
            
            item { Spacer(Modifier.height(30.dp)) }
        }
    }
}

@Composable
fun GuideQuickContact(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 16.dp).clickable { onClick() }) {
        Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = CircleShape, modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        }
        Text(label, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun GuideInfoItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Icon(icon, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, fontSize = 12.sp, color = Color.Gray)
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun GuideReviewItem(review: GuideReview) {
    Card(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(review.userName, fontWeight = FontWeight.Bold)
                Row { (1..review.rating).forEach { _ -> Icon(Icons.Default.Star, null, tint = Color(0xFFFFB000), modifier = Modifier.size(16.dp)) } }
            }
            Spacer(Modifier.height(8.dp))
            Text(review.comment, style = MaterialTheme.typography.bodySmall)
        }
    }
}
