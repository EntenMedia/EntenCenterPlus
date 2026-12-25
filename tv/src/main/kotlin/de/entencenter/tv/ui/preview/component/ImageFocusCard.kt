package de.entencenter.tv.ui.preview.component

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focus.focusProperties
import androidx.compose.foundation.focus.focusRequester
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Overflow
import androidx.compose.foundation.layout.align
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.BitmapPainter
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import de.entencenter.core.data.model.ImageItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ImageFocusCard(
    imageItem: ImageItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardSize: Dp = 180.dp,
    cornerRadius: Dp = 12.dp,
    focusBorderWidth: Dp = 4.dp,
    focusBorderColor: Color = Color(0xFFBB86FC),
    normalBorderColor: Color = Color(0xFF333333),
    titleMaxLines: Int = 2
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    var isFocused by remember { mutableStateOf(false) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loadStarted by remember { mutableStateOf(false) }

    val loadPath = imageItem.thumbnailPath.takeIf { it.isNotEmpty() } ?: imageItem.path

    LaunchedEffect(imageItem, loadPath) {
        if (!loadStarted) {
            loadStarted = true
            scope.launch {
                val decoded = withContext(Dispatchers.Default) {
                    BitmapFactory.decodeFile(loadPath)
                }
                bitmap = decoded
            }
        }
    }

    val borderColor = if (isFocused) focusBorderColor else normalBorderColor

    Box(
        modifier = modifier
            .focusRequester(focusRequester)
            .focusable()
            .focusProperties { onFocusChanged = { focused -> isFocused = focused } }
            .clickable { onClick() }
            .background(Color(0xFF1E1E1E), RoundedCornerShape(cornerRadius))
            .border(
                width = focusBorderWidth,
                color = borderColor,
                shape = RoundedCornerShape(cornerRadius)
            )
            .size(cardSize)
            .clipToBounds(),
        contentAlignment = Alignment.Center,
        contentDescription = imageItem.name
    ) {
        if (bitmap != null) {
            val bmp = bitmap!!
            Image(
                painter = BitmapPainter(bmp),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat())
                    .align(Alignment.Center)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(Color(0xFF2C2C2C), RoundedCornerShape(24.dp))
                    .align(Alignment.Center)
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 8.dp, bottom = 8.dp)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0x00000000), Color(0xB3000000)),
                        start = Alignment.TopCenter,
                        end = Alignment.BottomCenter
                    ),
                    shape = RoundedCornerShape(cornerRadius)
                )
        ) {
            Text(
                text = imageItem.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                color = Color.White,
                maxLines = titleMaxLines,
                overflow = Overflow.Ellipsis,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
