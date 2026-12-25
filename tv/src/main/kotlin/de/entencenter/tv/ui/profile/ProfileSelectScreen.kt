package de.entencenter.tv.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.BorderFocusIndicator
import androidx.compose.foundation.focus.focusable
import androidx.compose.foundation.focus.focusBorder
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.gridItems
import androidx.compose.material.icons.Icons
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.tv.material3.Scaffold
import androidx.tv.material3.Text
import androidx.tv.material3.TopAppBar
import androidx.tv.material3.TopAppBarDefaults
import de.entencenter.core.data.model.FskRating
import de.entencenter.core.data.model.UserProfile

data class ProfileSelectUiState(
    val profiles: List<UserProfile> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@Composable
fun ProfileSelectScreen(
    viewModel: ProfileViewModel,
    onProfileSelected: (UserProfile) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(modifier = Modifier.size(48.dp))
                    Text(
                        text = "Profile werden geladen…",
                        modifier = Modifier.padding(top = 16.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else if (uiState.error != null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Fehler beim Laden",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Text(
                        text = uiState.error ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Button(onClick = { viewModel.loadProfiles() }) {
                        Text(text = "Wiederholen")
                    }
                }
            }
        } else {
            ProfileSelectContent(
                profiles = uiState.profiles,
                viewModel = viewModel,
                onProfileSelected = onProfileSelected
            )
        }
    }
}

@Composable
private fun ProfileSelectContent(
    profiles: List<UserProfile>,
    viewModel: ProfileViewModel,
    onProfileSelected: (UserProfile) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Profil auswählen") },
                colors = TopAppBarDefaults.mediumContainerColor()
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Text(
                text = "Wähle dein Profil",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(
                    items = profiles,
                    key = { it.id }
                ) { profile ->
                    ProfileCard(
                        profile = profile,
                        onClick = {
                            viewModel.selectProfile(profile)
                            onProfileSelected(profile)
                        },
                        modifier = Modifier
                            .focusable()
                            .focusBorder(
                                focusBorder = BorderFocusIndicator(
                                    border = BorderStroke(4.dp, Color(0xFF03A9F4))
                                )
                            )
                            .aspectRatio(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = { viewModel.onAddProfile() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, bottom = 16.dp)
            ) {
                Text(text = "Profil hinzufügen")
            }

            Text(
                text = "FSK-Altersfreigabe: 0 = freigegeben · 6, 12, 16, 18 = Altersbeschränkung",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, bottom = 16.dp)
                    .wrapContentWidth(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun ProfileCard(
    profile: UserProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fskText = fskLabel(profile.fskRating)
    val cardColor = MaterialTheme.colorScheme.surfaceContainer

    Card(
        modifier = modifier
            .clickable(onClick = onClick)
            .background(color = cardColor, shape = MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium),
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = 4.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(avatarColor(profile.id))
                    .padding(16.dp)
            ) {
                Text(
                    text = profile.name.first().uppercase().toString(),
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp),
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Text(
                text = profile.name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            )

            Row(
                modifier = Modifier.padding(horizontal = 8.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "FSK-Hinweis",
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "FSK $fskText",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (profile.isAdmin) {
                Chip(
                    onClick = null,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Text(text = "Admin")
                }
            }
        }
    }
}

private fun fskLabel(rating: FskRating?): String {
    return when (rating) {
        FskRating.FSK_0 -> "0"
        FskRating.FSK_6 -> "6"
        FskRating.FSK_12 -> "12"
        FskRating.FSK_16 -> "16"
        FskRating.FSK_18 -> "18"
        else -> "–"
    }
}

private fun avatarColor(id: String): Color {
    var hash = 0
    for (c in id) hash = 31 * hash + c.code.toInt()
    val colors = listOf(
        Color(0xFF6200EE),
        Color(0xFF03A9F4),
        Color(0xFF4CAF50),
        Color(0xFFFF9800),
        Color(0xFF9C27B0),
        Color(0xFFE91E63)
    )
    return colors[Math.abs(hash) % colors.size]
}
