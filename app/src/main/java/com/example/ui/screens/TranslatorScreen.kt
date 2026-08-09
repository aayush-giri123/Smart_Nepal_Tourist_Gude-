package com.example.ui.screens

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.TravelViewModel
import java.util.*

data class Phrase(val english: String, val nepali: String, val pronunciation: String, val category: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TranslatorScreen(
    viewModel: TravelViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    
    DisposableEffect(Unit) {
        val ttsInstance = TextToSpeech(context) { _ -> }
        tts = ttsInstance
        onDispose {
            ttsInstance.stop()
            ttsInstance.shutdown()
        }
    }

    val phrases = listOf(
        Phrase("Hello / Greetings", "नमस्ते", "Namaste", "Greetings"),
        Phrase("How are you?", "तपाईंलाई कस्तो छ?", "Tapailai kasto cha?", "Greetings"),
        Phrase("I am fine.", "मलाई सन्चै छ।", "Malai sanchai cha.", "Greetings"),
        Phrase("Thank you.", "धन्यवाद।", "Dhanyabad.", "Courtesy"),
        Phrase("I am sorry.", "मलाई माफ गर्नुहोस्।", "Malai maaf garnuhos.", "Courtesy"),
        Phrase("How much does this cost?", "यसको कति पैसा हो?", "Yesko kati paisa ho?", "Shopping"),
        Phrase("It is too expensive.", "यो धेरै महँगो भयो।", "Yo dherai mahango bhayo.", "Shopping"),
        Phrase("Where is the toilet?", "शौचालय कहाँ छ?", "Toilet kahan cha?", "Directions"),
        Phrase("Have you eaten?", "खाना खानु भयो?", "Khana khanu bhayo?", "Social"),
        Phrase("What is your name?", "तपाईंको नाम के हो?", "Tapailai naam ke ho?", "Social"),
        Phrase("My name is...", "मेरो नाम ... हो।", "Mero naam ... ho.", "Social"),
        Phrase("I am from...", "म ... बाट आएको हुँ।", "Ma ... bata aayeko hun.", "Social"),
        Phrase("Excuse me / Listen.", "सुन्नुहोस् त।", "Sunnuhos ta.", "Courtesy"),
        Phrase("Water", "पानी", "Paani", "Essentials"),
        Phrase("Food", "खाना", "Khana", "Essentials"),
        Phrase("Help!", "मद्दत गर्नुहोस्!", "Maddat garnuhos!", "Emergency"),
        Phrase("Call a doctor.", "डाक्टर बोलाउनुहोस्।", "Doctor bolaunuhos.", "Emergency")
    )

    val categories = phrases.map { it.category }.distinct()
    var selectedCategory by remember { mutableStateOf("All") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(viewModel.getLabel("Pocket Nepali Translator", "नेपाली शब्दकोश"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            // Category Filter
            ScrollableTabRow(
                selectedTabIndex = if (selectedCategory == "All") 0 else categories.indexOf(selectedCategory) + 1,
                edgePadding = 16.dp,
                containerColor = Color.Transparent
            ) {
                Tab(
                    selected = selectedCategory == "All",
                    onClick = { selectedCategory = "All" },
                    text = { Text("All") }
                )
                categories.forEach { cat ->
                    Tab(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        text = { Text(cat) }
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val filteredPhrases = if (selectedCategory == "All") phrases else phrases.filter { it.category == selectedCategory }
                
                items(filteredPhrases) { phrase ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        elevation = CardDefaults.cardElevation(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(phrase.english, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(4.dp))
                                Text(phrase.nepali, fontSize = 20.sp, fontWeight = FontWeight.Medium)
                                Text(phrase.pronunciation, fontSize = 14.sp, color = MaterialTheme.colorScheme.secondary)
                            }
                            IconButton(
                                onClick = {
                                    tts?.setLanguage(Locale("ne", "NP"))
                                    tts?.speak(phrase.nepali, TextToSpeech.QUEUE_FLUSH, null, null)
                                },
                                colors = IconButtonDefaults.iconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer
                                )
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, "Play Audio", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }
                
                item {
                    Spacer(Modifier.height(20.dp))
                    Text(
                        "Note: Nepali Text-to-Speech support depends on your phone's Google Speech Services.",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
