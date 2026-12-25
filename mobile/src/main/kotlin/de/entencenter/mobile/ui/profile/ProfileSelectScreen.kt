package de.entencenter.mobile.ui.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHostController
import de.entencenter.core.data.model.UserProfile
import de.entencenter.mobile.ui.common.EmptyState
import de.entencenter.mobile.ui.common.ErrorState
import de.entencenter.mobile.ui.common.LoadingState

@Composable
fun ProfileSelectScreen(
    onProfileSelected: (UserProfile) -> Unit,
    navController: NavHostController,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val profiles = uiState.profiles
    val isLoading = uiState.isLoading
    val error = uiState.error
    var showFskInfo by remember { mutableStateOf(false) }

    if (isLoading) {
        LoadingState()
    } else if (error != null) {
        ErrorState(
            message = error,
            onRetry = { viewModel.loadProfiles() }
        )
    } else {
        ProfileSelectContent(
            profiles = profiles,
            onProfileSelected = { profile ->
                viewModel.selectProfile(profile)
                onProfileSelected(profile)
            },
            onEditProfile = { profileId ->
                navController.navigate("profile_edit/$profileId")
            },
            onAddProfile = {
                navController.navigate("profile_add")
            },
            onFskInfoClick = { showFskInfo = true }
        )
    }

    if (showFskInfo) {
        FskInfoDialog(
            onDismiss = { showFskInfo = false }
        )
    }
}

@Composable
private fun ProfileSelectContent(
    profiles: List<UserProfile>,
    onProfileSelected: (UserProfile) -> Unit,
    onEditProfile: (String) -> Unit,
    onAddProfile: () -> Unit,
    onFskInfoClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Profil auswählen",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(16.dp)
        )

        Text(
            text = "Die FSK-Altersfreigabe gilt für alle Inhalte dieses Profils.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, bottom = 8.dp)
        )

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onFskInfoClick) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "FSK-Information"
                )
            }
            Text(
                text = "Was bedeutet FSK?",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (profiles.isEmpty()) {
            EmptyState(
                title = "Keine Profile vorhanden",
                description = "Lege ein neues Profil an, um Entensender Plus zu nutzen.",
                onPrimaryAction = onAddProfile,
                primaryActionLabel = "Profil anlegen"
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWeight(),
                contentPadding = PaddingValues(16.dp)
            ) {
                items(profiles, key = { it.id }) { profile ->
                    ProfileRow(
                        profile = profile,
                        onClick = { onProfileSelected(profile) },
                        onEditClick = { onEditProfile(profile.id) }
                    )
                }
            }
        }

        Button(
            onClick = onAddProfile,
            modifier = Modifier.padding(16.dp).fillMaxWidth()
        ) {
            Text("Neues Profil anlegen")
        }
    }
}

@Composable
private fun ProfileRow(
    profile: UserProfile,
    onClick: () -> Unit,
    onEditClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer)
        ) {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile.name,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "FSK ${profile.fskRating} • ${if (profile.isAdmin) "Admin" else "Nutzer"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        IconButton(onClick = onEditClick) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Profil bearbeiten"
            )
        }
    }

    Divider()
}

@Composable
private fun FskInfoDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("FSK-Altersfreigabe") },
        text = {
            Text(
                "Die Freiwillige Selbstkontrolle der Filmwirtschaft (FSK) gibt an, ab welchem Alter Medien geeignet sind. " +
                "Profile mit einer FSK-Einschränkung zeigen nur Inhalte frei, die für das jeweilige Alter freigegeben sind."
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Verstanden")
            }
        }
    )
}
