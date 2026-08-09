package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.*
import com.google.android.gms.location.*

class MainActivity : ComponentActivity() {
    private val viewModel: TravelViewModel by viewModels()
    private val guideViewModel: GuideViewModel by viewModels()
    private val adminViewModel: AdminViewModel by viewModels()
    private val bookingViewModel: BookingViewModel by viewModels()
    
    private lateinit var fusedLocationClient: FusedLocationProviderClient

    private fun startLocationUpdates() {
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000).build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { loc ->
                    viewModel.updateUserLocation(loc.latitude, loc.longitude)
                }
            }
        }
        try {
            fusedLocationClient.requestLocationUpdates(request, callback, mainLooper)
        } catch (e: SecurityException) {
            // Permission handled in UI
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        startLocationUpdates()

        setContent {
            MyApplicationTheme {
                val user by viewModel.currentUser.collectAsStateWithLifecycle()
                val selectedDest by viewModel.selectedDestination.collectAsStateWithLifecycle()

                var showSplash by remember { mutableStateOf(true) }
                var showTranslator by remember { mutableStateOf(false) }
                var showChecklist by remember { mutableStateOf(false) }
                var showAssistant by remember { mutableStateOf(false) }
                var showGuideSignUp by remember { mutableStateOf(false) }
                var showBookingForm by remember { mutableStateOf<com.example.data.model.Guide?>(null) }
                var showGuideProfile by remember { mutableStateOf<com.example.data.model.Guide?>(null) }
                var showSosSheet by remember { mutableStateOf(false) }
                var currentTab by remember { mutableIntStateOf(0) }

                if (showSplash) {
                    SplashScreen(onFinish = { showSplash = false })
                } else if (user == null) {
                    if (showGuideSignUp) {
                        GuideSignUpScreen(
                            viewModel = guideViewModel,
                            onBack = { showGuideSignUp = false },
                            onSignUpSuccess = { showGuideSignUp = false }
                        )
                    } else {
                        AuthScreen(
                            viewModel = viewModel,
                            onAuthSuccess = { currentTab = 0 },
                            onRegisterGuide = { showGuideSignUp = true }
                        )
                    }
                } else {
                    when (user?.role) {
                        "ADMIN" -> AdminDashboardScreen(
                            viewModel = adminViewModel,
                            onLogout = { viewModel.userRepository.logout() }
                        )
                        "GUIDE" -> GuideDashboardScreen(
                            viewModel = guideViewModel,
                            onLogout = { viewModel.userRepository.logout() }
                        )
                        else -> { // TOURIST
                            if (showTranslator) {
                                TranslatorScreen(viewModel = viewModel, onBack = { showTranslator = false })
                            } else if (showChecklist) {
                                ChecklistScreen(viewModel = viewModel, onBack = { showChecklist = false })
                            } else if (showAssistant) {
                                TravelAssistantScreen(viewModel = viewModel, onBack = { showAssistant = false })
                            } else if (showGuideSignUp) {
                                GuideSignUpScreen(
                                    viewModel = guideViewModel,
                                    onBack = { showGuideSignUp = false },
                                    onSignUpSuccess = { showGuideSignUp = false }
                                )
                            } else if (showBookingForm != null) {
                                BookingFormScreen(
                                    guide = showBookingForm!!,
                                    user = user!!,
                                    onBack = { showBookingForm = null },
                                    onBookingSuccess = { showBookingForm = null; showGuideProfile = null }
                                )
                            } else if (showGuideProfile != null) {
                                val guideReviews by guideViewModel.reviews.collectAsStateWithLifecycle()
                                GuideProfileDetailScreen(
                                    guide = showGuideProfile!!,
                                    reviews = guideReviews,
                                    onBack = { showGuideProfile = null },
                                    onBook = { showBookingForm = showGuideProfile }
                                )
                            } else if (selectedDest != null) {
                                DestinationDetailScreen(
                                    viewModel = viewModel,
                                    onBack = { viewModel.selectDestination(null) },
                                    onNavigateToPlanner = { viewModel.selectDestination(null); currentTab = 2 },
                                    onNavigateToMap = { viewModel.selectDestination(null); currentTab = 3 }
                                )
                            } else {
                                if (showSosSheet) {
                                    SosBottomSheet(
                                        viewModel = viewModel,
                                        onDismiss = { showSosSheet = false }
                                    )
                                }

                                Scaffold(
                                    modifier = Modifier.fillMaxSize(),
                                    bottomBar = {
                                        NavigationBar {
                                            NavigationBarItem(
                                                selected = currentTab == 0,
                                                onClick = { currentTab = 0 },
                                                icon = { Icon(Icons.Default.Dashboard, "Home") },
                                                label = { Text("Home", fontSize = 10.sp) }
                                            )
                                            NavigationBarItem(
                                                selected = currentTab == 1,
                                                onClick = { currentTab = 1 },
                                                icon = { Icon(Icons.Default.Explore, "Explore") },
                                                label = { Text("Explore", fontSize = 10.sp) }
                                            )
                                            NavigationBarItem(
                                                selected = currentTab == 2,
                                                onClick = { currentTab = 2 },
                                                icon = { Icon(Icons.Default.AutoAwesome, "Planner") },
                                                label = { Text("Planner", fontSize = 10.sp) }
                                            )
                                            NavigationBarItem(
                                                selected = currentTab == 3,
                                                onClick = { currentTab = 3 },
                                                icon = { Icon(Icons.Default.Map, "Maps") },
                                                label = { Text("Maps", fontSize = 10.sp) }
                                            )
                                            NavigationBarItem(
                                                selected = currentTab == 4,
                                                onClick = { currentTab = 4 },
                                                icon = { Icon(Icons.Default.Groups, "Guides") },
                                                label = { Text("Guides", fontSize = 10.sp) }
                                            )
                                            NavigationBarItem(
                                                selected = currentTab == 5,
                                                onClick = { currentTab = 5 },
                                                icon = { Icon(Icons.Default.Person, "Hub") },
                                                label = { Text("Hub", fontSize = 10.sp) }
                                            )
                                        }
                                    },
                                    floatingActionButton = {
                                        if (currentTab != 3) { // Hide global FABs on Map Screen to avoid duplication with its tool column
                                            Column(horizontalAlignment = Alignment.End) {
                                                // SOS FAB
                                                FloatingActionButton(
                                                    onClick = { showSosSheet = true },
                                                    containerColor = MaterialTheme.colorScheme.error,
                                                    contentColor = Color.White,
                                                    shape = CircleShape
                                                ) {
                                                    Icon(Icons.Default.Warning, "Emergency SOS")
                                                }
                                                
                                                Spacer(modifier = Modifier.height(16.dp))

                                                // Aama Assistant FAB
                                                FloatingActionButton(
                                                    onClick = { showAssistant = true },
                                                    containerColor = MaterialTheme.colorScheme.primary,
                                                    contentColor = Color.White,
                                                    shape = CircleShape
                                                ) {
                                                    Icon(Icons.Default.SupportAgent, "AI Assistant")
                                                }
                                            }
                                        }
                                    }
                                ) { innerPadding ->
                                    Box(modifier = Modifier.padding(innerPadding)) {
                                        when (currentTab) {
                                            0 -> DashboardScreen(
                                                viewModel = viewModel,
                                                onNavigateToDestination = { id -> viewModel.selectDestination(id) },
                                                onNavigateToAllDestinations = { currentTab = 1 },
                                                onNavigateToAssistant = { showAssistant = true },
                                                onNavigateToSos = { showSosSheet = true }
                                            )
                                            1 -> ExploreScreen(
                                                viewModel = viewModel,
                                                onNavigateToDestination = { id -> viewModel.selectDestination(id) }
                                            )
                                            2 -> PlannerScreen(viewModel = viewModel)
                                            3 -> MapScreen(
                                                viewModel = viewModel,
                                                onNavigateToGuideProfile = { guide ->
                                                    guideViewModel.fetchReviews(guide.id)
                                                    showGuideProfile = guide
                                                },
                                                onNavigateToBooking = { guide ->
                                                    showBookingForm = guide
                                                },
                                                onNavigateToDestination = { id ->
                                                    viewModel.selectDestination(id)
                                                },
                                                onNavigateToAssistant = { showAssistant = true },
                                                onNavigateToSos = { showSosSheet = true }
                                            )
                                            4 -> BrowseGuidesScreen(
                                                viewModel = guideViewModel,
                                                onBookGuide = { guide ->
                                                    guideViewModel.fetchReviews(guide.id)
                                                    showGuideProfile = guide
                                                }
                                            )
                                            5 -> ProfileScreen(
                                                viewModel = viewModel,
                                                onLogout = { currentTab = 0 },
                                                onNavigateToTranslator = { showTranslator = true },
                                                onNavigateToChecklist = { showChecklist = true },
                                                onRegisterGuide = { showGuideSignUp = true }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
