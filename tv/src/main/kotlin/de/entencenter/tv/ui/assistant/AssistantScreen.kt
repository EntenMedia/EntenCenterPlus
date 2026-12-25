package de.entencenter.tv.ui.assistant

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.runtime.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.rememberCoroutineScope

@Composable
fun AssistantScreen(
    viewModel: AssistantViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()

    var messageText by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }

    fun sendMessage() {
        if (messageText.isBlank() || isSending) return
        isSending = true
        viewModel.sendMessage()
        messageText = ""
        isSending = false
        scope.launch {
            listState.scrollToItem(uiState.messages.lastOrNull()?.id ?: "")
        }
        focusManager.moveFocus(FocusDirection.Next)
    }

    LaunchedEffect(uiState.messages) {
        listState.scrollToItem(uiState.messages.lastOrNull()?.id ?: "")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyUp && keyEvent.key == Key.Back) {
                    onNavigateBack()
                    true
                } else false
            }
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(16.dp),
            state = listState
        ) {
            items(
                items = uiState.messages,
                key = { it.id }
            ) { message ->
                ChatMessageComponent(
                    message = message,
                    onClick = { viewModel.onMessageClicked(message) }
                )
            }
        }

        uiState.error?.let { error ->
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 16.dp, bottom = 8.dp)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            TextField(
                value = messageText,
                onValueChange = {
                    messageText = it
                    viewModel.onDraftChanged(it)
                },
                label = { Text(text = "Nachricht") },
                placeholder = { Text(text = "Tippe deine Frage hier...") },
                leadingIcon = {
                    if (isSending) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                },
                trailingIcon = {
                    IconButton(
                        onClick = { sendMessage() },
                        enabled = messageText.isNotBlank() && !isSending
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Nachricht senden"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .onKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyUp && keyEvent.key == Key.Enter) {
                            sendMessage()
                            true
                        } else false
                    },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                singleLine = false,
                maxLines = 4,
                textStyle = TextStyle(fontSize = 16.sp)
            )
        }
    }
}

@Composable
private fun ChatMessageComponent(
    message: AssistantMessage,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clickable(onClick = onClick),
        horizontalArrangement = if (message is AssistantMessage.User) Arrangement.End else Arrangement.Start
    ) {
        Text(
            text = message.text,
            modifier = Modifier
                .padding(12.dp)
                .background(
                    color = if (message is AssistantMessage.User) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.medium
                )
        )
    }
}
