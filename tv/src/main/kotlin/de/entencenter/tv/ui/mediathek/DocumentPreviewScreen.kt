package de.entencenter.tv.ui.mediathek

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.weight
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Card
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.Scaffold
import androidx.tv.material3.Text
import androidx.tv.material3.TopAppBar
import de.entencenter.core.data.model.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun DocumentPreviewScreen(
    mediaItem: MediaItem,
    onBack: () -> Unit,
    onOpen: () -> Unit,
    onDownload: () -> Unit
) {
    val context = LocalContext.current
    var previewImageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var previewError by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    LaunchedEffect(mediaItem) {
        previewImageBitmap.value = null
        previewError.value = null
        isLoading.value = true

        var renderFile: java.io.File? = null
        var shouldDeleteTemp = false

        try {
            withContext(Dispatchers.Default) {
                val path = mediaItem.path
                val mime = mediaItem.mimeType ?: ""

                if (path.isNullOrBlank()) {
                    previewError.value = "Kein Pfad angegeben"
                    return@withContext
                }

                renderFile = try {
                    if (path.startsWith("http://") || path.startsWith("https://")) {
                        shouldDeleteTemp = true
                        val url = java.net.URL(path)
                        val cacheFile = java.io.File(context.cacheDir, "preview_${System.currentTimeMillis()}.tmp")
                        url.openStream().use { input ->
                            cacheFile.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        cacheFile
                    } else {
                        java.io.File(path)
                    }
                } catch (e: Exception) {
                    null
                }

                if (renderFile == null || !renderFile.exists()) {
                    previewError.value = "Datei nicht gefunden oder nicht erreichbar"
                    return@withContext
                }

                when {
                    mime.startsWith("image/") -> {
                        val bitmap = BitmapFactory.decodeFile(renderFile.absolutePath)
                        if (bitmap != null) {
                            previewImageBitmap.value = bitmap.toImageBitmap()
                        } else {
                            previewError.value = "Bild konnte nicht geladen werden"
                        }
                    }
                    mime == "application/pdf" -> {
                        ParcelFileDescriptor.open(renderFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                            PdfRenderer(pfd).use { renderer ->
                                if (renderer.pageCount == 0) {
                                    previewError.value = "PDF enthält keine Seiten"
                                } else {
                                    val page = renderer.openPage(0)
                                    try {
                                        val width = page.width
                                        val height = page.height
                                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                        previewImageBitmap.value = bitmap.toImageBitmap()
                                    } finally {
                                        page.close()
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        previewError.value = "Vorschau für diesen Dateityp nicht unterstützt"
                    }
                }
            }
        } catch (e: Exception) {
            previewError.value = "Vorschau konnte nicht erstellt werden: ${e.message ?: e.toString()}"
        } finally {
            isLoading.value = false
            if (shouldDeleteTemp) {
                renderFile?.delete()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Dokumentvorschau") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Zurück"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isLoading && previewImageBitmap == null && previewError == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }

            previewError?.let { error ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Description,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = Color.Red
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(text = error, style = MaterialTheme.typography.titleMedium)
                }
            }

            previewImageBitmap?.let { imageBitmap ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = "Vorschau von ${mediaItem.path?.substringAfterLast("/") ?: "Dokument"}",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(onClick = onOpen) {
                            Text(text = "Öffnen")
                        }
                        Button(onClick = onDownload) {
                            Text(text = "Herunterladen")
                        }
                    }
                }
            }
        }
    }
}
