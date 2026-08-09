package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AiTravelGuide
import com.example.data.model.ChatMessage
import com.example.ui.viewmodel.TravelViewModel
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelAssistantScreen(
    viewModel: TravelViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val isTyping = viewModel.isAssistantTyping
    val listState = rememberLazyListState()

    var messageText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }

    // TTS & Speech Recognizer Setup
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    val speechRecognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }

    DisposableEffect(Unit) {
        tts = TextToSpeech(context) { _ -> }
        onDispose {
            tts?.stop()
            tts?.shutdown()
            speechRecognizer.destroy()
        }
    }

    val recognizerIntent = remember {
        Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
        }
    }

    LaunchedEffect(chatHistory.size, isTyping) {
        if (chatHistory.isNotEmpty()) {
            listState.animateScrollToItem(chatHistory.size - 1)
        }
    }

    val suggestedQuestions = listOf(
        "Best time to visit Everest?",
        "Do I need a permit for Annapurna?",
        "Hotels in Janakpur?",
        "Local food to try in Pokhara?"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.SupportAgent, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Aama AI Guide", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("Online | Expert Guide", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null) }
                },
                actions = {
                    IconButton(onClick = { viewModel.clearChat() }) { Icon(Icons.Default.DeleteSweep, null) }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 8.dp) {
                Column {
                    if (chatHistory.isEmpty()) {
                        Row(
                            modifier = Modifier.padding(8.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            suggestedQuestions.forEach { q ->
                                AssistChip(
                                    onClick = { viewModel.sendMessageToAssistant(q) },
                                    label = { Text(q, fontSize = 11.sp) }
                                )
                            }
                        }
                    }
                    
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = messageText,
                            onValueChange = { messageText = it },
                            placeholder = { Text("Ask about Nepal...") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(24.dp),
                            trailingIcon = {
                                IconButton(onClick = {
                                    if (isListening) {
                                        speechRecognizer.stopListening()
                                        isListening = false
                                    } else {
                                        speechRecognizer.setRecognitionListener(object : RecognitionListener {
                                            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
                                            override fun onResults(results: Bundle?) {
                                                val res = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                                                res?.firstOrNull()?.let { viewModel.sendMessageToAssistant(it) }
                                                isListening = false
                                            }
                                            override fun onBeginningOfSpeech() {}
                                            override fun onRmsChanged(rmsdB: Float) {}
                                            override fun onBufferReceived(buffer: ByteArray?) {}
                                            override fun onEndOfSpeech() { isListening = false }
                                            override fun onError(error: Int) { isListening = false }
                                            override fun onPartialResults(partialResults: Bundle?) {}
                                            override fun onEvent(eventType: Int, params: Bundle?) {}
                                        })
                                        speechRecognizer.startListening(recognizerIntent)
                                    }
                                }) {
                                    Icon(
                                        if (isListening) Icons.Default.MicOff else Icons.Default.Mic,
                                        null,
                                        tint = if (isListening) Color.Red else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        FloatingActionButton(
                            onClick = {
                                if (messageText.isNotBlank() && !isTyping) {
                                    viewModel.sendMessageToAssistant(messageText)
                                    messageText = ""
                                }
                            },
                            shape = CircleShape,
                            containerColor = if (isTyping) Color.Gray else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, null, tint = Color.White)
                        }
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(chatHistory) { message ->
                ChatBubble(message, tts)
            }
            if (isTyping) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Aama is thinking...", fontSize = 12.sp, color = Color.Gray)
                        Spacer(Modifier.width(8.dp))
                        CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage, tts: TextToSpeech?) {
    val isUser = message.role == "user"
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (isUser) {
            UserBubble(message.content)
        } else {
            DefaultAiBubble(message.content, tts)
        }
        Text(
            text = if (isUser) "You" else "Aama",
            fontSize = 10.sp,
            color = Color.Gray,
            modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp)
        )
    }
}

@Composable
fun UserBubble(content: String) {
    ElevatedCard(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 4.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.primary),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier.widthIn(max = 300.dp)
    ) {
        Text(
            text = content,
            color = Color.White,
            modifier = Modifier.padding(16.dp),
            fontSize = 15.sp,
            lineHeight = 22.sp
        )
    }
}

@Composable
fun DefaultAiBubble(content: String, tts: TextToSpeech?) {
    ElevatedCard(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 4.dp, bottomEnd = 20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier.widthIn(max = 340.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Enhanced Rendering for the custom format
            content.split("\n").forEach { line ->
                val trimmed = line.trim()
                when {
                    trimmed.startsWith("━━━━━━━━━━━━") -> {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 8.dp),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )
                    }
                    trimmed.startsWith("🌸") || trimmed.startsWith("🙏") -> {
                        Text(
                            text = trimmed,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    trimmed.startsWith("📍") || trimmed.startsWith("✨") || 
                    trimmed.startsWith("🗺") || trimmed.startsWith("🍛") || 
                    trimmed.startsWith("💡") || trimmed.startsWith("🌦") || 
                    trimmed.startsWith("💰") -> {
                        Text(
                            text = trimmed,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    trimmed.startsWith("•") -> {
                        Row(modifier = Modifier.padding(start = 8.dp, top = 2.dp, bottom = 2.dp)) {
                            Text("•", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(trimmed.substring(1).trim(), fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    }
                    trimmed.isNotBlank() -> {
                        Text(
                            text = trimmed,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
            
            Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { tts?.speak(content, TextToSpeech.QUEUE_FLUSH, null, null) }) {
                    Icon(Icons.Default.VolumeUp, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}
