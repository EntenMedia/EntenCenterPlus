package de.entencenter.tv.ui.profile

import androidx.compose.foundation.focus.focusable
import androidx.compose.foundation.focus.focusRequester
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import de.entencenter.core.data.model.FskRating

@Composable
fun ProfileEditScreen(
    viewModel: ProfileViewModel = hiltViewModel(),
    onNavigateUp: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val nameFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        nameFocusRequester.requestFocus()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Profil bearbeiten") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Profil",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(top = 16.dp, bottom = 24.dp)
            )

            // Name
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Name",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                OutlinedTextField(
                    value = state.name,
                    onValueChange = { viewModel.updateName(it) },
                    label = { Text(text = "Profilname") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .focusRequester(nameFocusRequester)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // FSK Altersfreigabe
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Altersfreigabe (FSK)",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val ratings = listOf(
                        FskRating.FSK_0,
                        FskRating.FSK_6,
                        FskRating.FSK_12,
                        FskRating.FSK_16,
                        FskRating.FSK_18
                    )
                    ratings.forEach { rating ->
                        val selected = state.fskRating == rating
                        Button(
                            onClick = { viewModel.updateFskRating(rating) },
                            selected = selected,
                            modifier = Modifier
                                .width(80.dp)
                                .height(56.dp)
                                .focusable()
                        ) {
                            Text(
                                text = rating.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) Color.White else Color.Unspecified
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Profilbild
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                Text(
                    text = "Profilbild",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    state.profileImageUrl?.let { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = "Aktuelles Profilbild",
                            modifier = Modifier.size(96.dp),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = state.imageUrlInput,
                            onValueChange = { viewModel.updateImageUrl(it) },
                            label = { Text(text = "Bild-URL") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                        )
                        Button(
                            onClick = { viewModel.saveImageUrl() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .padding(top = 8.dp)
                                .focusable()
                        ) {
                            Text(text = "Bild übernehmen")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Aktionen
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = { viewModel.cancel() },
                    modifier = Modifier.width(120.dp).height(56.dp).focusable()
                ) {
                    Text(text = "Abbrechen")
                }
                Spacer(modifier = Modifier.width(16.dp))
                Button(
                    onClick = { viewModel.save() },
                    modifier = Modifier.width(120.dp).height(56.dp).focusable()
                ) {
                    Text(text = "Speichern")
                }
            }

            state.error?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFFF0000),
                    modifier = Modifier.padding(horizontal = 16.dp, top = 16.dp)
                )
            }

            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(48.dp))
                }
            }
        }
    }
}
