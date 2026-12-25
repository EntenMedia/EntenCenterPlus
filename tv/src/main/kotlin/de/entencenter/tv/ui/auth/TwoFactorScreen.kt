package de.entencenter.tv.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.tv.material3.Button
import androidx.tv.material3.OutlinedTextField
import androidx.tv.material3.Text
import androidx.tv.material3.TextButton
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@HiltViewModel
class TwoFactorViewModel @Inject constructor() : ViewModel() {

    val code by mutableStateOf("")
    val isLoading by mutableStateOf(false)
    val error by mutableStateOf<String?>(null)
    val isVerified by mutableStateOf(false)

    fun onCodeChanged(code: String) {
        this.code = code.filter { it.isDigit() }.take(6)
        error = null
    }

    fun onVerify() {
        if (code.length != 6) {
            error = "Bitte geben Sie einen vollständigen 6-stelligen Code ein."
            return
        }
        isLoading = true
        error = null
        viewModelScope.launch {
            delay(1500)
            isLoading = false
            if (code == "123456") {
                isVerified = true
            } else {
                error = "Ungültiger Bestätigungscode. Bitte versuchen Sie es erneut."
            }
        }
    }

    fun onResendCode() {
        isLoading = true
        error = null
        viewModelScope.launch {
            delay(1500)
            isLoading = false
            error = "Ein neuer Bestätigungscode wurde versendet."
        }
    }
}

@Composable
fun TwoFactorScreen(
    viewModel: TwoFactorViewModel = hiltViewModel(),
    onVerified: () -> Unit = {},
    onCancel: () -> Unit = {}
) {
    val isLoading by viewModel.isLoading
    val error by viewModel.error
    val isVerified by viewModel.isVerified

    LaunchedEffect(isVerified) {
        if (isVerified) {
            onVerified()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Zwei-Faktor-Authentifizierung",
            style = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Text(
            text = "Geben Sie den 6-stelligen Code ein, der an Ihre registrierte E-Mail-Adresse gesendet wurde.",
            style = TextStyle(fontSize = 18.sp),
            color = Color(0xFF757575),
            modifier = Modifier.padding(bottom = 32.dp)
        )

        OutlinedTextField(
            value = viewModel.code.value,
            onValueChange = {
                val filtered = it.filter { it.isDigit() }.take(6)
                viewModel.onCodeChanged(filtered)
            },
            label = { Text(text = "Bestätigungscode") },
            placeholder = { Text(text = "000000") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            maxLength = 6,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(0.7f)
        )

        error?.let { errorMessage ->
            Text(
                text = errorMessage,
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Medium),
                color = Color(0xFFB3261E),
                modifier = Modifier.padding(top = 16.dp, bottom = 24.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(0.7f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { viewModel.onVerify() },
                enabled = !isLoading,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (isLoading) "Prüfe..." else "Bestätigen",
                    style = TextStyle(fontSize = 16.sp)
                )
            }

            Button(
                onClick = { viewModel.onResendCode() },
                enabled = !isLoading,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Erneut senden",
                    style = TextStyle(fontSize = 16.sp)
                )
            }
        }

        TextButton(
            onClick = onCancel,
            modifier = Modifier.padding(top = 24.dp)
        ) {
            Text(text = "Abbrechen")
        }
    }
}
