package de.entencenter.mobile.ui.assistant

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.keyboard.KeyboardOptions
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import java.util.Locale

@Composable
fun AssistantScreen(
    viewModel: AssistantViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.error) {
        uiState.error?.let { error ->
            snackbarHostState.showSnackbar(message = error)
        }
    }

    var inputText by remember { mutableStateOf("") }

    val tts = remember(context) {
        TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                it.setLanguage(Locale.GERMANY)
            }
        }
    }
    DisposableEffect(tts) {
        onDispose {
            tts.shutdown()
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.SpeechRecognition()) { result: ActivityResult ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (matches?.isNotEmpty() == true) {
                inputText = matches.firstOrNull() ?: ""
            }
        }
    }

    val sendMessage = {
        val text = inputText.trim()
        if (text.isNotEmpty()) {
            inputText = ""
            scope.launch {
                viewModel.sendMessage(text)
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SnackbarHost(hostState = snackbarHostState) { snackbarData ->
            Snackbar(snackbarData = snackbarData)
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp)
        ) {
            items(uiState.messages) { message ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
                ) {
                    val bubbleModifier = Modifier
                        .padding(vertical = 4.dp)
                        .background(
                            color = if (message.isUser) Color(0xFF6200EE) else Color(0xFFF5F5F5),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .padding(8.dp, 12.dp, 8.dp, 12.dp)

                    if (message.isUser) {
                        Text(
                            text = message.text,
                            modifier = bubbleModifier,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = message.text,
                            modifier = bubbleModifier,
                            color = Color.Black
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    imeAction = ImeAction.Send,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    label = { Text(text = "Nachricht eingeben...") },
                    trailingIcon = {
                        IconButton(onClick = { speechLauncher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)) }) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Spracheingabe"
                            )
                        }
                    }
                )

                IconButton(
                    onClick = sendMessage,
                    enabled = inputText.isNotBlank()
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Senden"
                    )
                }
            }
        }
    }
}
