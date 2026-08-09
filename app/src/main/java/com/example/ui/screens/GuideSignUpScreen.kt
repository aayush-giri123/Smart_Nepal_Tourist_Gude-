package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.GuideViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuideSignUpScreen(viewModel: GuideViewModel, onBack: () -> Unit, onSignUpSuccess: () -> Unit) {
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    
    var profileUri by remember { mutableStateOf<Uri?>(null) }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    var citizenshipFrontUri by remember { mutableStateOf<Uri?>(null) }
    var citizenshipBackUri by remember { mutableStateOf<Uri?>(null) }
    var licenseUri by remember { mutableStateOf<Uri?>(null) }
    val certificateUris = remember { mutableStateListOf<Uri>() }

    val profileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { profileUri = it }
    val coverLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { coverUri = it }
    val cfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { citizenshipFrontUri = it }
    val cbLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { citizenshipBackUri = it }
    val licenseLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { licenseUri = it }
    val certLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> uri?.let { certificateUris.add(it) } }

    Scaffold(
        topBar = { 
            TopAppBar(
                title = { Text("Guide Registration", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                }
            ) 
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SectionHeader("Profile Photos")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { profileLauncher.launch("image/*") }, modifier = Modifier.weight(1f)) {
                    Text(if (profileUri == null) "Profile Photo" else "Profile ✅")
                }
                Button(onClick = { coverLauncher.launch("image/*") }, modifier = Modifier.weight(1f)) {
                    Text(if (coverUri == null) "Cover Photo" else "Cover ✅")
                }
            }

            SectionHeader("Personal Information")
            OutlinedTextField(value = viewModel.guideSignUpState.fullName, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(fullName = it) }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = viewModel.guideSignUpState.dob, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(dob = it) }, label = { Text("Date of Birth (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth())
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Male", "Female", "Other").forEach { g ->
                    FilterChip(
                        selected = viewModel.guideSignUpState.gender == g,
                        onClick = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(gender = g) },
                        label = { Text(g) }
                    )
                }
            }

            OutlinedTextField(value = viewModel.guideSignUpState.phoneNumber, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(phoneNumber = it) }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = viewModel.guideSignUpState.email, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(email = it) }, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = confirmPassword, onValueChange = { confirmPassword = it }, label = { Text("Confirm Password") }, modifier = Modifier.fillMaxWidth())
            
            SectionHeader("Location Details")
            OutlinedTextField(value = viewModel.guideSignUpState.province, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(province = it) }, label = { Text("Province") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = viewModel.guideSignUpState.district, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(district = it) }, label = { Text("District") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = viewModel.guideSignUpState.municipality, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(municipality = it) }, label = { Text("Municipality") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = viewModel.guideSignUpState.ward, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(ward = it) }, label = { Text("Ward No.") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = viewModel.guideSignUpState.address, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(address = it) }, label = { Text("Exact Address") }, modifier = Modifier.fillMaxWidth())

            SectionHeader("Professional Information")
            OutlinedTextField(value = viewModel.guideSignUpState.citizenshipNumber, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(citizenshipNumber = it) }, label = { Text("Citizenship Number") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = viewModel.guideSignUpState.licenseNumber, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(licenseNumber = it) }, label = { Text("Government License Number") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = viewModel.guideSignUpState.experienceYears, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(experienceYears = it) }, label = { Text("Experience (Years)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = viewModel.guideSignUpState.languagesSpoken, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(languagesSpoken = it) }, label = { Text("Languages (e.g. English, Nepali)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = viewModel.guideSignUpState.dailyPrice, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(dailyPrice = it) }, label = { Text("Daily Price (NPR)") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = viewModel.guideSignUpState.aboutMe, onValueChange = { viewModel.guideSignUpState = viewModel.guideSignUpState.copy(aboutMe = it) }, label = { Text("About Me") }, modifier = Modifier.fillMaxWidth(), minLines = 3)

            SectionHeader("Upload Documents")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { cfLauncher.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (citizenshipFrontUri == null) "Upload Citizenship Front" else "Citizenship Front ✅")
                }
                Button(onClick = { cbLauncher.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (citizenshipBackUri == null) "Upload Citizenship Back" else "Citizenship Back ✅")
                }
                Button(onClick = { licenseLauncher.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                    Text(if (licenseUri == null) "Upload Guide License" else "License ✅")
                }
                
                Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text("Certificates (Optional)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(Modifier.height(8.dp))
                        certificateUris.forEachIndexed { index, _ ->
                            Text("• Certificate ${index + 1} Attached", fontSize = 12.sp)
                        }
                        TextButton(onClick = { certLauncher.launch("image/*") }) {
                            Icon(Icons.Default.Add, null)
                            Spacer(Modifier.width(4.dp))
                            Text("Add Certificate")
                        }
                    }
                }
            }

            Button(
                onClick = { 
                    if (citizenshipFrontUri != null && citizenshipBackUri != null && password == confirmPassword) {
                        viewModel.registerGuide(
                            password = password,
                            profileUri = profileUri,
                            coverUri = coverUri,
                            citizenshipFrontUri = citizenshipFrontUri!!,
                            citizenshipBackUri = citizenshipBackUri!!,
                            licenseUri = licenseUri,
                            certificateUris = certificateUris,
                            onSuccess = onSignUpSuccess
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth().height(64.dp),
                enabled = !viewModel.isLoading,
                shape = RoundedCornerShape(16.dp)
            ) {
                if (viewModel.isLoading) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                } else {
                    Text("Submit Application", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            }
            
            viewModel.errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title, 
        fontSize = 18.sp, 
        fontWeight = FontWeight.ExtraBold, 
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp)
    )
}
