package de.entencenter.mobile.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.keyboard.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController

enum class LoginMethod {
    PASSWORD, GUEST, API_TOKEN, SSH_KEY
}

data class LoginUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val requiresTwoFactor: Boolean = false
)

@Composable
fun LoginScreen(
    navController: NavHostController,
    onTwoFactor: () -> Unit = {},
    viewModel: AuthViewModel = hiltViewModel()
) {
    var method by remember { mutableStateOf(LoginMethod.PASSWORD) }

    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var guestName by remember { mutableStateOf("") }
    var apiToken by remember { mutableStateOf("") }
    var sshKey by remember { mutableStateOf("") }
    var sshPassphrase by remember { mutableStateOf("") }
    var tokenlessHome by remember { mutableStateOf(false) }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.requiresTwoFactor) {
        if (uiState.requiresTwoFactor) {
            onTwoFactor()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Anmeldung") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .wrapContentSize(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "EntenCenter+",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "Bitte melden Sie sich an",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                SegmentedButton(
                    selectedValue = method,
                    onValueChange = { method = it },
                    modifier = Modifier.widthIn(max = 560.dp)
                ) {
                    SegmentedButtonButton(
                        value = LoginMethod.PASSWORD,
                        onClick = { method = LoginMethod.PASSWORD }
                    ) {
                        Text(text = "Passwort")
                    }
                    SegmentedButtonButton(
                        value = LoginMethod.GUEST,
                        onClick = { method = LoginMethod.GUEST }
                    ) {
                        Text(text = "Gast")
                    }
                    SegmentedButtonButton(
                        value = LoginMethod.API_TOKEN,
                        onClick = { method = LoginMethod.API_TOKEN }
                    ) {
                        Text(text = "API-Token")
                    }
                    SegmentedButtonButton(
                        value = LoginMethod.SSH_KEY,
                        onClick = { method = LoginMethod.SSH_KEY }
                    ) {
                        Text(text = "SSH-Schlüssel")
                    }
                }

                Spacer(Modifier.height(16.dp))

                when (method) {
                    LoginMethod.PASSWORD -> {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text(text = "Benutzername") },
                            placeholder = { Text(text = "z. B. max.mustermann") },
                            modifier = Modifier.widthIn(max = 560.dp),
                            singleLine = true,
                            imeAction = ImeAction.Next
                        )
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(text = "Passwort") },
                            placeholder = { Text(text = "••••••••") },
                            modifier = Modifier.widthIn(max = 560.dp),
                            singleLine = true,
                            password = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done)
                        )
                        Row(
                            modifier = Modifier.widthIn(max = 560.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = tokenlessHome,
                                onCheckedChange = { tokenlessHome = it }
                            )
                            Text(
                                text = "Im Heimnetz tokenlos anmelden",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                    LoginMethod.GUEST -> {
                        OutlinedTextField(
                            value = guestName,
                            onValueChange = { guestName = it },
                            label = { Text(text = "Gastname (optional)") },
                            placeholder = { Text(text = "Gast") },
                            modifier = Modifier.widthIn(max = 560.dp),
                            singleLine = true
                        )
                    }
                    LoginMethod.API_TOKEN -> {
                        OutlinedTextField(
                            value = apiToken,
                            onValueChange = { apiToken = it },
                            label = { Text(text = "API-Token") },
                            placeholder = { Text(text = "Ihr persönlicher API-Token") },
                            modifier = Modifier.widthIn(max = 560.dp),
                            singleLine = true,
                            password = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                    LoginMethod.SSH_KEY -> {
                        OutlinedTextField(
                            value = sshKey,
                            onValueChange = { sshKey = it },
                            label = { Text(text = "Privater SSH-Schlüssel") },
                            placeholder = { Text(text = "-----BEGIN OPENSSH PRIVATE KEY-----") },
                            modifier = Modifier.widthIn(max = 560.dp).height(140.dp),
                            maxLines = 10,
                            minLines = 4
                        )
                        OutlinedTextField(
                            value = sshPassphrase,
                            onValueChange = { sshPassphrase = it },
                            label = { Text(text = "Passphrase (optional)") },
                            modifier = Modifier.widthIn(max = 560.dp),
                            singleLine = true,
                            password = true,
                            visualTransformation = PasswordVisualTransformation()
                        )
                    }
                }

                uiState.errorMessage?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .padding(horizontal = 8.dp)
                            .align(Alignment.Start)
                    )
                }

                Spacer(Modifier.height(20.dp))

                val buttonText = when (method) {
                    LoginMethod.GUEST -> "Als Gast anmelden"
                    else -> "Anmelden"
                }

                Button(
                    onClick = {
                        when (method) {
                            LoginMethod.PASSWORD ->
                                if (tokenlessHome) {
                                    viewModel.loginTokenlessHomeNetwork()
                                } else {
                                    viewModel.login(username, password)
                                }
                            LoginMethod.GUEST ->
                                viewModel.loginGuest()
                            LoginMethod.API_TOKEN -> viewModel.loginApiToken(apiToken)
                            LoginMethod.SSH_KEY ->
                                viewModel.loginSshKey(sshKey, sshPassphrase.takeIf { it.isNotBlank() })
                        }
                    },
                    enabled = !uiState.isLoading,
                    modifier = Modifier.widthIn(max = 560.dp)
                ) {
                    Text(text = buttonText)
                }
            }
        }
    }
}
