package de.entencenter.mobile.ui.mediathek

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextAlign
import androidx.compose.ui.unit.dp
import de.entencenter.core.data.model.MediaItem
import de.entencenter.mobile.theme.MobileTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.rememberCoroutineScope
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.charset.Charset
import kotlin.math.coerceAtLeast
import kotlin.math.coerceAtMost

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentPreviewScreen(
    mediaItem: MediaItem,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val mimeType = mediaItem.mimeType ?: "application/octet-stream"
    val isPdf = mimeType == "application/pdf"
    val isText = mimeType.startsWith("text/")
    val isImage = mimeType.startsWith("image/")

    var page by remember { mutableIntStateOf(0) }
    var pageCount by remember { mutableIntStateOf(0) }
    var pdfBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var textContent by remember { mutableStateOf<String?>(null) }
    var imageBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(false) }

    val filePath = mediaItem.path
    val file = if (filePath != null) File(filePath) else null

    LaunchedEffect(mediaItem, file) {
        error = null
        pdfBitmap = null
        textContent = null
        imageBitmap = null
        page = 0
        pageCount = 0

        if (file == null || !file.exists()) {
            withContext(Dispatchers.Main) {
                error = "Dokumentdatei nicht gefunden."
            }
            return@LaunchedEffect
        }

        withContext(Dispatchers.Main) { isLoading = true }

        try {
            when {
                isPdf -> {
                    val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    try {
                        PdfRenderer(descriptor).use { renderer ->
                            val count = renderer.pageCount
                            withContext(Dispatchers.Main) { pageCount = count }
                            val bitmap = renderPdfPage(renderer, page, context)
                            withContext(Dispatchers.Main) {
                                pdfBitmap = bitmap
                            }
                        }
                    } finally {
                        descriptor.close()
                    }
                }
                isText -> {
                    val content = file.readText(Charset.defaultCharset())
                    withContext(Dispatchers.Main) { textContent = content }
                }
                isImage -> {
                    val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                    withContext(Dispatchers.Main) {
                        imageBitmap = if (bitmap != null) bitmap.asImageBitmap() else null
                        if (bitmap == null) {
                            error = "Bild konnte nicht geladen werden."
                        }
                    }
                }
                else -> {
                    withContext(Dispatchers.Main) {
                        error = "Vorschau für diesen Dokumenttyp nicht unterstützt."
                    }
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                error = "Fehler beim Laden: ${e.message ?: e.toString()}"
            }
        } finally {
            withContext(Dispatchers.Main) { isLoading = false }
        }
    }

    MobileTheme {
        Scaffold(
            modifier = modifier,
            topBar = {
                TopAppBar(
                    title = { Text(mediaItem.displayTitle) },
                    navigationIcon = {
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Schließen"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.mediumTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    )
                )
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                if (isLoading) {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                } else if (error != null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = "Fehler",
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = error ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                textAlign = TextAlign.Center
                            )
                            Button(
                                onClick = onClose,
                                modifier = Modifier.padding(top = 16.dp)
                            ) {
                                Text("Schließen")
                            }
                        }
                    }
                } else {
                    when {
                        isPdf -> PdfPreviewContent(
                            mediaItem = mediaItem,
                            page = page,
                            pageCount = pageCount,
                            bitmap = pdfBitmap,
                            onPageChanged = { newPage ->
                                page = newPage.coerceAtLeast(0).coerceAtMost(pageCount - 1)
                            },
                            onRender = { newPage ->
                                scope.launch {
                                    val f = File(mediaItem.path ?: "")
                                    val descriptor = ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
                                    try {
                                        PdfRenderer(descriptor).use { renderer ->
                                            val bitmap = renderPdfPage(renderer, newPage, context)
                                            withContext(Dispatchers.Main) {
                                                pdfBitmap = bitmap
                                                page = newPage
                                            }
                                        }
                                    } finally {
                                        descriptor.close()
                                    }
                                }
                            }
                        )
                        isText -> TextPreviewContent(text = textContent ?: "")
                        isImage -> ImagePreviewContent(bitmap = imageBitmap)
                        else -> Box(Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PdfPreviewContent(
    mediaItem: MediaItem,
    page: Int,
    pageCount: Int,
    bitmap: ImageBitmap?,
    onPageChanged: (Int) -> Unit,
    onRender: (Int) -> Unit
) {
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize()) {
        bitmap?.let {
            Image(
                bitmap = it,
                modifier = Modifier
                    .weight(1f)
                    .align(Alignment.CenterHorizontally),
                contentDescription = "Dokumentseite ${page + 1} von $pageCount"
            )
        } ?: Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator()
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (page > 0) {
                        val previous = page - 1
                        onPageChanged(previous)
                        onRender(previous)
                    }
                },
                enabled = page > 0
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Vorherige Seite"
                )
            }

            Text(
                text = "Seite ${page + 1} von $pageCount",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )

            IconButton(
                onClick = {
                    if (page < pageCount - 1) {
                        val next = page + 1
                        onPageChanged(next)
                        onRender(next)
                    }
                },
                enabled = page < pageCount - 1
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = "Nächste Seite"
                )
            }
        }
    }
}

@Composable
private fun TextPreviewContent(text: String) {
    Column(Modifier.fillMaxSize()) {
        Text(
            text = text,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
private fun ImagePreviewContent(bitmap: ImageBitmap?) {
    Column(Modifier.fillMaxSize()) {
        bitmap?.let {
            Image(
                bitmap = it,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .align(Alignment.CenterHorizontally),
                contentDescription = "Dokumentbild"
            )
        } ?: Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text("Kein Bild verfügbar.")
        }
    }
}

private suspend fun renderPdfPage(
    renderer: PdfRenderer,
    pageIndex: Int,
    context: Context
): ImageBitmap {
    return withContext(Dispatchers.Default) {
        val pdfPage = renderer.openPage(pageIndex)
        try {
            val width = pdfPage.width
            val height = pdfPage.height
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            pdfPage.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap.asImageBitmap()
        } finally {
            pdfPage.close()
        }
    }
}
