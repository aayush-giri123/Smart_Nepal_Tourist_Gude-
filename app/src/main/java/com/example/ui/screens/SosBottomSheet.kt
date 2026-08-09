package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.viewmodel.TravelViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SosBottomSheet(
    viewModel: TravelViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val contacts by viewModel.emergencyContacts.collectAsStateWithLifecycle()
    
    var showAddContact by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newPhone by remember { mutableStateOf("") }
    var newRelation by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 40.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, "Emergency", tint = Color.Red, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(12.dp))
                Text("Emergency Assistance", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold)
            }

            // Location Info Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Current Location", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(4.dp))
                    Text("Nepal (Region Detected)", color = Color.Gray, fontSize = 12.sp)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Color.Gray.copy(alpha = 0.2f))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Lat: ${String.format(Locale.US, "%.4f", viewModel.userLatitude)}", fontSize = 13.sp)
                        Text("Lng: ${String.format(Locale.US, "%.4f", viewModel.userLongitude)}", fontSize = 13.sp)
                    }
                }
            }

            // Action Grid
            Text("Emergency Actions", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            
            Button(
                onClick = {
                    val googleMapsUrl = "https://www.google.com/maps/search/?api=1&query=${viewModel.userLatitude},${viewModel.userLongitude}"
                    val shareText = """
                        🚨 EMERGENCY SOS - SMART NEPAL 🚨
                        I need immediate assistance! 
                        
                        My Live Location: $googleMapsUrl
                        Coordinates: ${viewModel.userLatitude}, ${viewModel.userLongitude}
                    """.trimIndent()
                    
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(intent, "Share My Live Location"))
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)) // Emergency Red
            ) {
                Icon(Icons.Default.Share, null)
                Spacer(Modifier.width(10.dp))
                Text("Broadcast My Live Location", fontWeight = FontWeight.ExtraBold)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SosActionButton("Nepal Police", "100", Icons.Default.LocalPolice, Color(0xFF1B5E20), Modifier.weight(1f))
                SosActionButton("Ambulance", "102", Icons.Default.LocalHospital, Color(0xFFC62828), Modifier.weight(1f))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SosActionButton("Tourist Police", "1144", Icons.Default.Security, Color(0xFF1565C0), Modifier.weight(1f))
                SosActionButton("Fire Brigade", "101", Icons.Default.FireTruck, Color(0xFFE65100), Modifier.weight(1f))
            }

            HorizontalDivider(color = Color.Gray.copy(alpha = 0.2f))
            
            Text("Personal Emergency Contacts", fontWeight = FontWeight.Bold)
            
            if (contacts.isEmpty()) {
                Text("No personal contacts added yet.", fontSize = 12.sp, color = Color.Gray)
            } else {
                contacts.forEach { contact ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.name, fontWeight = FontWeight.Bold)
                                Text("${contact.relation} • ${contact.phone}", fontSize = 12.sp, color = Color.Gray)
                            }
                            IconButton(onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}"))
                                context.startActivity(intent)
                            }) { Icon(Icons.Default.Call, null, tint = Color(0xFF1B5E20)) }
                            IconButton(onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${contact.phone}"))
                                context.startActivity(intent)
                            }) { Icon(Icons.Default.Sms, null, tint = Color(0xFF1565C0)) }
                            IconButton(onClick = { viewModel.deleteEmergencyContact(contact.id) }) {
                                Icon(Icons.Default.Delete, null, tint = Color.Red)
                            }
                        }
                    }
                }
            }
            
            if (showAddContact) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = newPhone, onValueChange = { newPhone = it }, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = newRelation, onValueChange = { newRelation = it }, label = { Text("Relation") }, modifier = Modifier.fillMaxWidth())
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = {
                                if (newName.isNotBlank() && newPhone.isNotBlank()) {
                                    viewModel.saveEmergencyContact(newName, newPhone, newRelation)
                                    newName = ""; newPhone = ""; newRelation = ""; showAddContact = false
                                }
                            }, modifier = Modifier.weight(1f)) { Text("Save") }
                            OutlinedButton(onClick = { showAddContact = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                        }
                    }
                }
            } else {
                OutlinedButton(onClick = { showAddContact = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add Emergency Contact")
                }
            }

            HorizontalDivider(color = Color.Gray.copy(alpha = 0.2f))
            
            Text("Nearby Emergency Services", fontWeight = FontWeight.Bold)
            
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EmergencyNavButton("Hospitals", Icons.Default.MedicalServices, Modifier.weight(1f)) {
                    val gmmIntentUri = Uri.parse("geo:${viewModel.userLatitude},${viewModel.userLongitude}?q=hospitals")
                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { setPackage("com.google.android.apps.maps") }
                    context.startActivity(mapIntent)
                }
                EmergencyNavButton("Pharmacies", Icons.Default.MedicalInformation, Modifier.weight(1f)) {
                    val gmmIntentUri = Uri.parse("geo:${viewModel.userLatitude},${viewModel.userLongitude}?q=pharmacy")
                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { setPackage("com.google.android.apps.maps") }
                    context.startActivity(mapIntent)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                EmergencyNavButton("Police Station", Icons.Default.Shield, Modifier.weight(1f)) {
                    val gmmIntentUri = Uri.parse("geo:${viewModel.userLatitude},${viewModel.userLongitude}?q=police+station")
                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { setPackage("com.google.android.apps.maps") }
                    context.startActivity(mapIntent)
                }
                EmergencyNavButton("Fire Station", Icons.Default.LocalFireDepartment, Modifier.weight(1f)) {
                    val gmmIntentUri = Uri.parse("geo:${viewModel.userLatitude},${viewModel.userLongitude}?q=fire+station")
                    val mapIntent = Intent(Intent.ACTION_VIEW, gmmIntentUri).apply { setPackage("com.google.android.apps.maps") }
                    context.startActivity(mapIntent)
                }
            }

            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Close Emergency Center", color = Color.Gray)
            }
        }
    }
}

@Composable
fun SosActionButton(label: String, number: String, icon: ImageVector, color: Color, modifier: Modifier) {
    val context = LocalContext.current
    Surface(
        onClick = {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
        },
        modifier = modifier,
        color = color.copy(alpha = 0.1f),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, null, tint = color, modifier = Modifier.size(24.dp))
            Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = color)
            Text(number, fontSize = 10.sp, color = color.copy(alpha = 0.8f))
        }
    }
}

@Composable
fun EmergencyNavButton(label: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(10.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
    ) {
        Icon(icon, null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}
