package com.a0768_1.ui.player

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.NavigateBefore
import androidx.compose.material.icons.filled.NavigateNext
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.a0768_1.util.MediaTypeHelper
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaPlayerScreen(
    uri: Uri,
    title: String,
    filePath: String?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val nameForKind = filePath ?: uri.lastPathSegment ?: title
    val kind = MediaTypeHelper.kindOf(nameForKind)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (kind) {
                MediaTypeHelper.MediaKind.AUDIO,
                MediaTypeHelper.MediaKind.VIDEO -> {
                    ExoPlayerContent(uri = uri, isVideo = kind == MediaTypeHelper.MediaKind.VIDEO)
                }
                MediaTypeHelper.MediaKind.IMAGE -> {
                    ImageViewer(uri = uri)
                }
                MediaTypeHelper.MediaKind.EBOOK -> {
                    val ext = MediaTypeHelper.extOf(nameForKind)
                    when (ext) {
                        "pdf" -> PdfViewer(uri = uri, filePath = filePath)
                        "txt", "rtf" -> TextViewer(uri = uri)
                        "epub", "mobi", "azw", "azw3", "fb2" -> {
                            UnsupportedHint(
                                "电子书格式 .$ext 需专用解析库。\n" +
                                "当前支持 PDF / TXT 直接阅读。\n" +
                                "可将文件导入后使用系统或其他阅读器打开。"
                            )
                        }
                        else -> UnsupportedHint("暂不支持该电子书格式：.$ext")
                    }
                }
                MediaTypeHelper.MediaKind.UNKNOWN -> {
                    UnsupportedHint("无法识别的文件类型，无法在应用内播放。")
                }
            }
        }
    }
}

/** 音视频：ExoPlayer，Activity 销毁 / 离开时自动释放，不后台播放 */
@Composable
private fun ExoPlayerContent(uri: Uri, isVideo: Boolean) {
    val context = LocalContext.current
    val exoPlayer = remember {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
            playWhenReady = true
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            exoPlayer.stop()
            exoPlayer.release()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    useController = true
                }
            },
            modifier = if (isVideo) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            }
        )
        if (!isVideo) {
            Spacer(Modifier.height(24.dp))
            Text(
                "音频播放中（离开本页即停止）",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}

/** 图片查看：支持双指缩放与拖动 */
@Composable
private fun ImageViewer(uri: Uri) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(0.5f, 5f)
                    offsetX += pan.x
                    offsetY += pan.y
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = uri,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offsetX,
                    translationY = offsetY
                )
        )
    }
}

/** PDF 阅读：系统 PdfRenderer，逐页浏览 */
@Composable
private fun PdfViewer(uri: Uri, filePath: String?) {
    val context = LocalContext.current
    var pageCount by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(0) }
    var pageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var renderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }

    DisposableEffect(uri, filePath) {
        try {
            val descriptor = when {
                !filePath.isNullOrBlank() -> {
                    ParcelFileDescriptor.open(File(filePath), ParcelFileDescriptor.MODE_READ_ONLY)
                }
                else -> {
                    context.contentResolver.openFileDescriptor(uri, "r")
                }
            }
            if (descriptor == null) {
                error = "无法打开 PDF 文件"
            } else {
                pfd = descriptor
                val r = PdfRenderer(descriptor)
                renderer = r
                pageCount = r.pageCount
                if (pageCount > 0) {
                    val page = r.openPage(0)
                    val bmp = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    pageBitmap = bmp
                }
            }
        } catch (e: Exception) {
            error = "PDF 打开失败：${e.message}"
        }
        onDispose {
            try {
                renderer?.close()
                pfd?.close()
            } catch (_: Exception) {}
        }
    }

    fun loadPage(index: Int) {
        val r = renderer ?: return
        if (index !in 0 until pageCount) return
        try {
            val page = r.openPage(index)
            val bmp = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            page.close()
            pageBitmap?.recycle()
            pageBitmap = bmp
            currentPage = index
        } catch (e: Exception) {
            error = e.message
        }
    }

    Column(Modifier.fillMaxSize()) {
        if (error != null) {
            Text(
                error!!,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(16.dp)
            )
            return@Column
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.DarkGray),
            contentAlignment = Alignment.Center
        ) {
            pageBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "PDF 第 ${currentPage + 1} 页",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { loadPage(currentPage - 1) },
                enabled = currentPage > 0
            ) {
                Icon(Icons.Default.NavigateBefore, contentDescription = "上一页")
            }
            Text("${currentPage + 1} / $pageCount")
            IconButton(
                onClick = { loadPage(currentPage + 1) },
                enabled = currentPage < pageCount - 1
            ) {
                Icon(Icons.Default.NavigateNext, contentDescription = "下一页")
            }
        }
    }
}

/** 纯文本阅读 */
@Composable
private fun TextViewer(uri: Uri) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("加载中…") }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uri) {
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val reader = BufferedReader(InputStreamReader(input, Charsets.UTF_8))
                text = reader.readText()
            } ?: run { error = "无法读取文件" }
        } catch (e: Exception) {
            error = e.message
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        if (error != null) {
            Text(error!!, color = MaterialTheme.colorScheme.error)
        } else {
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun UnsupportedHint(msg: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            msg,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(24.dp)
        )
    }
}
