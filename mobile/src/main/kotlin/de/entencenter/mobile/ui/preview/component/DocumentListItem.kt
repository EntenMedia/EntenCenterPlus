package de.entencenter.mobile.ui.preview.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.shape.RoundedShape
import androidx.compose.foundation.selection.Role
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DocumentItem(
    val id: String,
    val title: String,
    val subtitle: String?,
    val mimeType: String?,
    val sizeInBytes: Long?,
    val lastModifiedMillis: Long?,
    val icon: ImageVector?,
    val isSelected: Boolean = false
)

@Composable
fun DocumentListItem(
    document: DocumentItem,
    onClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    isSelected: Boolean = document.isSelected
) {
    val colorScheme = MaterialTheme.colorScheme

    val containerColor = if (isSelected) {
        colorScheme.primaryContainer
    } else {
        colorScheme.surface
    }

    val borderStroke = if (isSelected) {
        BorderStroke(2.dp, colorScheme.primary)
    } else {
        BorderStroke(0.dp, Color.Unspecified)
    }

    val icon = document.icon ?: documentIconFor(document.mimeType)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .background(containerColor)
            .border(borderStroke)
            .clip(RoundedShape(12.dp))
            .clickable(
                enabled = true,
                onClickLabel = document.title,
                role = Role.ListItem,
                onClick = onClick
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(
                    if (isSelected) colorScheme.primary else colorScheme.surfaceVariant,
                    RoundedShape(8.dp)
                )
                .padding(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) Color.White else colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = document.title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            val subtitleText = buildString {
                document.subtitle?.let { append(it); append("  •  ") }
                document.sizeInBytes?.let { append(formatFileSize(it)); append("  •  ") }
                document.lastModifiedMillis?.let { append(formatDate(it)) }
            }.trimEnd(" • ".toCharArray())

            if (subtitleText.isNotEmpty()) {
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Icon(
            imageVector = Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(8.dp)
        )
    }
}

private fun documentIconFor(mimeType: String?): ImageVector {
    return when (mimeType?.lowercase()) {
        "application/pdf" -> Icons.Default.Description
        in listOf("image/jpeg", "image/png", "image/webp", "image/gif", "image/bmp") -> Icons.Default.Image
        in listOf("audio/mpeg", "audio/wav", "audio/ogg", "audio/mp4", "audio/x-m4a") -> Icons.Default.MusicNote
        in listOf("video/mp4", "video/mpeg", "video/quicktime", "video/x-msvideo", "video/webm") -> Icons.Default.PlayCircleOutline
        in listOf("text/plain", "text/csv", "text/html", "text/xml") -> Icons.Default.TextFields
        in listOf(
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/rtf"
        ) -> Icons.Default.Description
        in listOf(
            "application/vnd.ms-excel",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        ) -> Icons.Default.InsertDriveFile
        in listOf(
            "application/vnd.ms-powerpoint",
            "application/vnd.openxmlformats-officedocument.presentationml.presentation"
        ) -> Icons.Default.Presentation
        else -> Icons.Default.InsertDriveFile
    }
}

private fun formatFileSize(bytes: Long): String {
    val kb = bytes / 1024
    return if (kb < 1024) {
        "$kb KB"
    } else {
        val mb = kb / 1024
        if (mb < 1024) "$mb MB" else "${mb / 1024} GB"
    }
}

private fun formatDate(millis: Long): String {
    return SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY).format(Date(millis))
}

@Composable
fun DocumentListItemPreview() {
    MaterialTheme {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            DocumentListItem(
                document = DocumentItem(
                    id = "1",
                    title = "Rechnung_2024.pdf",
                    subtitle = "Dokumente",
                    mimeType = "application/pdf",
                    sizeInBytes = 2L * 1024 * 1024,
                    lastModifiedMillis = System.currentTimeMillis(),
                    icon = null,
                    isSelected = false
                ),
                onClick = {}
            )

            Spacer(modifier = Modifier.height(8.dp))

            DocumentListItem(
                document = DocumentItem(
                    id = "2",
                    title = "Urlaubsfoto.jpg",
                    subtitle = "Bilder • Familie",
                    mimeType = "image/jpeg",
                    sizeInBytes = 5L * 1024 * 1024,
                    lastModifiedMillis = System.currentTimeMillis() - 86400000,
                    icon = null,
                    isSelected = true
                ),
                onClick = {}
            )

            Spacer(modifier = Modifier.height(8.dp))

            DocumentListItem(
                document = DocumentItem(
                    id = "3",
                    title = "Serienfolge.mkv",
                    subtitle = "Videos",
                    mimeType = "video/mp4",
                    sizeInBytes = 350L * 1024 * 1024,
                    lastModifiedMillis = System.currentTimeMillis() - 172800000,
                    icon = null,
                    isSelected = false
                ),
                onClick = {}
            )
        }
    }
}

@Preview(showBackground = true, name = "DocumentListItem Preview")
@Composable
fun DocumentListItemPreviewWrapper() {
    DocumentListItemPreview()
}
