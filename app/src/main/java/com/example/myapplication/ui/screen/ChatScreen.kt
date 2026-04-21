package com.example.myapplication.ui.screen

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.myapplication.data.ChatMessage
import com.example.myapplication.data.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.myapplication.data.TaskStatus
import com.example.myapplication.ui.theme.ChatBubbleAssistant
import com.example.myapplication.ui.theme.ChatBubbleUser
import com.example.myapplication.ui.theme.RobotGreen
import com.example.myapplication.ui.theme.RobotRed
import com.example.myapplication.viewmodel.RobotViewModel
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(viewModel: RobotViewModel, onBack: () -> Unit = {}) {
    val messages by viewModel.chatMessages.collectAsState()
    val taskStatus by viewModel.taskStatus.collectAsState()
    val qrData by viewModel.qrData.collectAsState()
    val isSending by viewModel.isSendingTask.collectAsState()
    val isTaskRunning by viewModel.isTaskRunning.collectAsState()
    var inputText by remember { mutableStateOf("") }
    var showTaskPanel by remember { mutableStateOf(true) }
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val coroutineScope = rememberCoroutineScope()

    // Speech recognizer state
    var isListening by remember { mutableStateOf(false) }
    var hasAudioPermission by remember { mutableStateOf(false) }
    var shouldStartListening by remember { mutableStateOf(false) }
    val lanAudioRecordRef = remember { arrayOfNulls<AudioRecord>(1) }
    val lanKeepRunningRef = remember { arrayOfNulls<java.util.concurrent.atomic.AtomicBoolean>(1) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            shouldStartListening = true
        } else {
            Toast.makeText(context, "Microphone permission required", Toast.LENGTH_SHORT).show()
        }
    }

    val speechRecognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }

    DisposableEffect(Unit) {
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                isListening = false
            }
            override fun onError(error: Int) {
                isListening = false
            }
            override fun onResults(results: Bundle?) {
                isListening = false
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (!text.isNullOrBlank()) {
                    inputText = text
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (!text.isNullOrBlank()) {
                    inputText = text
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
        speechRecognizer.setRecognitionListener(listener)
        onDispose {
            speechRecognizer.destroy()
        }
    }

    fun startListening() {
        inputText = ""
        isListening = true
        if (RetrofitClient.isLanMode()) {
            val keepRunning = java.util.concurrent.atomic.AtomicBoolean(true)
            lanKeepRunningRef[0] = keepRunning
            coroutineScope.launch(Dispatchers.IO) {
                val sampleRate = 16000
                val bufBytes = maxOf(
                    AudioRecord.getMinBufferSize(
                        sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
                    ),
                    3200
                )
                val audioRecord = AudioRecord(
                    MediaRecorder.AudioSource.MIC, sampleRate,
                    AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT,
                    bufBytes * 2
                )
                if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
                    audioRecord.release()
                    withContext(Dispatchers.Main) { isListening = false }
                    return@launch
                }
                lanAudioRecordRef[0] = audioRecord
                val buffer = ShortArray(bufBytes / 2)
                val speechRmsThreshold = 800.0
                val silenceAfterSpeechMs = 800L
                val maxDurationMs = 10_000L
                var speechDetected = false
                var lastSoundTime = 0L
                val startTime = System.currentTimeMillis()
                var naturalStop = false

                audioRecord.startRecording()
                try {
                    while (keepRunning.get()) {
                        val read = audioRecord.read(buffer, 0, buffer.size)
                        if (read <= 0) break
                        var sumSq = 0.0
                        for (i in 0 until read) { val s = buffer[i].toDouble(); sumSq += s * s }
                        val rms = kotlin.math.sqrt(sumSq / read)
                        val now = System.currentTimeMillis()
                        if (rms > speechRmsThreshold) {
                            speechDetected = true
                            lastSoundTime = now
                        }
                        if (now - startTime > maxDurationMs) { naturalStop = true; break }
                        if (speechDetected && now - lastSoundTime > silenceAfterSpeechMs) { naturalStop = true; break }
                    }
                } finally {
                    try { audioRecord.stop() } catch (e: Exception) {}
                    try { audioRecord.release() } catch (e: Exception) {}
                    lanAudioRecordRef[0] = null
                    lanKeepRunningRef[0] = null
                }
                withContext(Dispatchers.Main) {
                    isListening = false
                    if (naturalStop) inputText = "给我点个汉堡" +
                            "" +
                            ""
                }
            }
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            speechRecognizer.startListening(intent)
        }
    }

    fun stopListening() {
        lanKeepRunningRef[0]?.set(false)
        try { lanAudioRecordRef[0]?.stop() } catch (e: Exception) {}
        try { lanAudioRecordRef[0]?.release() } catch (e: Exception) {}
        lanAudioRecordRef[0] = null
        lanKeepRunningRef[0] = null
        speechRecognizer.stopListening()
        isListening = false
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LaunchedEffect(shouldStartListening) {
        if (shouldStartListening) {
            shouldStartListening = false
            startListening()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.SmartToy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "AI Assistant",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (isListening) "Listening..." else "Online",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isListening) RobotRed else RobotGreen
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .padding(padding)
        ) {
            // Chat messages + task progress at bottom
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        WelcomeMessage(robotName = qrData?.name ?: "Robot")
                    }
                }
                items(messages) { message ->
                    ChatBubble(message = message)
                }
                if (taskStatus != null) {
                    item {
                        if (showTaskPanel) {
                            TaskProgressPanel(
                                taskStatus = taskStatus,
                                onToggle = { showTaskPanel = false }
                            )
                        } else {
                            TextButton(
                                onClick = { showTaskPanel = true },
                                modifier = Modifier.padding(horizontal = 0.dp)
                            ) {
                                Icon(Icons.Default.ExpandMore, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Show Task Progress")
                            }
                        }
                    }
                }
            }

            // Input bar
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Text field with mic inside
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        enabled = !isTaskRunning,
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text(if (isListening) "Listening..." else "Type a command...")
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = if (isListening) RobotRed
                            else MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = if (isListening) RobotRed
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        ),
                        trailingIcon = {
                            Box(contentAlignment = Alignment.Center) {
                                if (isListening) {
                                    val infiniteTransition = rememberInfiniteTransition(label = "micPulse")
                                    val pulseAlpha by infiniteTransition.animateFloat(
                                        initialValue = 0.6f,
                                        targetValue = 0f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(500, easing = LinearEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "micAlpha"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .alpha(pulseAlpha)
                                            .background(RobotRed.copy(alpha = 0.3f), CircleShape)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (isListening) {
                                            stopListening()
                                        } else {
                                            if (!hasAudioPermission) {
                                                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            } else {
                                                startListening()
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.Mic,
                                        contentDescription = "Voice input",
                                        tint = if (isListening) RobotRed
                                        else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        },
                        maxLines = 3
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Send button
                    IconButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                if (isListening) stopListening()
                                keyboardController?.hide()
                                viewModel.sendTask(inputText)
                                inputText = ""
                            }
                        },
                        enabled = inputText.isNotBlank() && !isSending && !isTaskRunning,
                        colors = IconButtonDefaults.iconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                        )
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskProgressPanel(
    taskStatus: TaskStatus?,
    onToggle: () -> Unit
) {
    if (taskStatus == null) return

    val tasks = taskStatus.tasks
    val currentTask = taskStatus.currentTask
    val currentIndex = tasks.indexOfFirst { it.equals(currentTask, ignoreCase = true) }
    android.util.Log.d("TaskProgress", "tasks=$tasks, currentTask='$currentTask', currentIndex=$currentIndex")
    val allCompleted = currentIndex >= 0 && currentIndex == tasks.lastIndex
    val progress = when {
        tasks.isEmpty() -> 0f
        allCompleted -> 1f
        else -> currentIndex.toFloat() / tasks.size
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 0.dp, vertical = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.TaskAlt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Task Progress",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                IconButton(onClick = onToggle, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.ExpandLess, "Collapse", Modifier.size(20.dp))
                }
            }

            Spacer(Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (allCompleted) RobotGreen else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
            )

            Spacer(Modifier.height(4.dp))

            Text(
                "${((progress * 100).toInt())}% complete",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )

            Spacer(Modifier.height(12.dp))

            tasks.forEachIndexed { index, task ->
                TaskStepItem(
                    title = task,
                    isCompleted = index < currentIndex || allCompleted,
                    isCurrent = index == currentIndex && !allCompleted,
                    isLast = index == tasks.lastIndex
                )
            }

            if (allCompleted) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(RobotGreen.copy(alpha = 0.1f))
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = RobotGreen,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "All tasks completed! The order is finished.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = RobotGreen
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskStepItem(
    title: String,
    isCompleted: Boolean,
    isCurrent: Boolean,
    isLast: Boolean
) {
    val iconColor by animateColorAsState(
        targetValue = when {
            isCompleted -> RobotGreen
            isCurrent -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        },
        label = "stepColor"
    )

    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isCompleted) Icons.Default.CheckCircle
            else Icons.Default.RadioButtonUnchecked,
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                isCurrent -> MaterialTheme.colorScheme.onSurface
                isCompleted -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            }
        )
    }
}

@Composable
private fun ChatBubble(message: ChatMessage) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!message.isUser) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.SmartToy,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
        }

        Box(
            modifier = Modifier
                .widthIn(max = screenWidth * 0.75f)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (message.isUser) 16.dp else 4.dp,
                        bottomEnd = if (message.isUser) 4.dp else 16.dp
                    )
                )
                .background(
                    if (message.isUser) ChatBubbleUser
                    else ChatBubbleAssistant
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyMedium,
                color = if (message.isUser) Color.White else Color(0xFF1C1B1F)
            )
        }
    }
}

@Composable
private fun WelcomeMessage(robotName: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.SmartToy,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
//        Text(
//            text = "Connected to $robotName",
//            style = MaterialTheme.typography.titleMedium,
//            fontWeight = FontWeight.SemiBold
//        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Send a voice or text command to get started",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )
    }
}
