package com.a0768_1.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onPuzzle: () -> Unit,
    onCrop: () -> Unit,
    onHistory: () -> Unit,
    onSettings: () -> Unit,
    onSearch: () -> Unit,
    onMedia: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("0768-1 工具箱") },
                actions = {
                    IconButton(onClick = onSearch) {
                        Icon(Icons.Default.Search, contentDescription = "搜索")
                    }
                    IconButton(onClick = onSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "设置")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "工具箱",
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(8.dp))

            FeatureCard(
                title = "图片拼图",
                subtitle = "两种模式：图片适配拼图 / 拼图块适配图片",
                icon = Icons.Default.GridView,
                onClick = onPuzzle
            )
            FeatureCard(
                title = "长图裁剪",
                subtitle = "等距框选导出 · 比例盒子 · 自定义间距",
                icon = Icons.Default.Crop,
                onClick = onCrop
            )
            FeatureCard(
                title = "媒体播放",
                subtitle = "音频 / 视频 / 图片 / PDF·TXT，应用内播放，离开即停",
                icon = Icons.Default.PlayCircle,
                onClick = onMedia
            )
            FeatureCard(
                title = "历史记录",
                subtitle = "拼图与裁剪历史，可搜索、可关闭",
                icon = Icons.Default.History,
                onClick = onHistory
            )
        }
    }
}

@Composable
private fun FeatureCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        }
    }
}
