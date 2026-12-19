package com.a0768_1.ui.privatevault

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.a0768_1.data.PrivateVault
import com.a0768_1.ui.player.MediaPlayerActivity
import com.a0768_1.util.MediaTypeHelper
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateVaultScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val vault = remember { PrivateVault(context) }
    var selectedCategory by remember { mutableStateOf("images") }
    var files by remember { mutableStateOf(vault.listFiles(selectedCategory)) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val mime = context.contentResolver.getType(it)
            vault.importFile(it, mime)
            // 若导入类型对应其他分类，切换过去
            val cat = when {
                mime?.startsWith("image/") == true -> "images"
                mime?.startsWith("video/") == true -> "videos"
                mime?.contains("pdf") == true || mime?.contains("text") == true ||
                mime?.contains("document") == true -> "docs"
                else -> selectedCategory
            }
            selectedCategory = cat
            files = vault.listFiles(selectedCategory)
        }
    }

    fun openInPlayer(file: File) {
        if (!MediaTypeHelper.isPlayable(file.name)) {
            return
        }
        val intent = Intent(context, MediaPlayerActivity::class.java).apply {
            putExtra(MediaPlayerActivity.EXTRA_PATH, file.absolutePath)
            putExtra(MediaPlayerActivity.EXTRA_TITLE, file.name)
            putExtra(MediaPlayerActivity.EXTRA_URI, Uri.fromFile(file).toString())
        }
        context.startActivity(intent)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("私密资料") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        importLauncher.launch(arrayOf("*/*"))
                    }) {
                        Icon(Icons.Default.Add, contentDescription = "导入")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ScrollableTabRow(selectedTabIndex = vault.listCategories().indexOf(selectedCategory).coerceAtLeast(0)) {
                vault.listCategories().forEach { cat ->
                    Tab(
                        selected = selectedCategory == cat,
                        onClick = {
                            selectedCategory = cat
                            files = vault.listFiles(cat)
                        },
                        text = { Text(cat) }
                    )
                }
            }

            Text(
                text = "存储路径：${vault.getRootPath()}\n点击文件可在应用内播放/查看（离开即停）",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(files, key = { it.absolutePath }) { file ->
                    val playable = MediaTypeHelper.isPlayable(file.name)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (playable) Modifier.clickable { openInPlayer(file) }
                                else Modifier
                            )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(file.name, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${file.length() / 1024} KB · ${MediaTypeHelper.kindOf(file).name}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (playable) {
                                IconButton(onClick = { openInPlayer(file) }) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "播放")
                                }
                            }
                            IconButton(onClick = {
                                vault.deleteFile(file)
                                files = vault.listFiles(selectedCategory)
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "删除")
                            }
                        }
                    }
                }
            }
        }
    }
}
