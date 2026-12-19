package com.a0768_1.ui.player

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.a0768_1.util.MediaTypeHelper

/**
 * 媒体浏览器入口：打开本地文件并在应用内播放。
 * 支持常见音频、视频、图片、PDF/TXT。
 * 离开播放页或退出应用即停止，需重新打开。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaBrowserScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    val openDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri ?: return@rememberLauncherForActivityResult
        // 持久读权限
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: Exception) {}
        val name = uri.lastPathSegment ?: "媒体"
        val intent = Intent(context, MediaPlayerActivity::class.java).apply {
            putExtra(MediaPlayerActivity.EXTRA_URI, uri.toString())
            putExtra(MediaPlayerActivity.EXTRA_TITLE, name)
        }
        context.startActivity(intent)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("媒体播放") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "在应用内打开并播放常见格式。离开播放页或退出应用后需重新打开。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )

            Button(
                onClick = {
                    openDoc.launch(arrayOf(
                        "audio/*", "video/*", "image/*",
                        "application/pdf", "text/plain",
                        "application/epub+zip", "*/*"
                    ))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.FolderOpen, null)
                Spacer(Modifier.width(8.dp))
                Text("选择文件打开")
            }

            Divider()
            Text("支持格式", style = MaterialTheme.typography.titleSmall)

            SupportRow(Icons.Default.AudioFile, "音频", "mp3, aac, m4a, wav, flac, ogg, opus…")
            SupportRow(Icons.Default.VideoFile, "视频", "mp4, mkv, webm, 3gp, mov…")
            SupportRow(Icons.Default.Image, "图片", "jpg, png, gif, webp, bmp…")
            SupportRow(Icons.Default.MenuBook, "电子书", "pdf, txt（epub 等需专用库，当前提示）")
        }
    }
}

@Composable
private fun SupportRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(desc, style = MaterialTheme.typography.bodySmall)
        }
    }
}
