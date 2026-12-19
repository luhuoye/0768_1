package com.a0768_1.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.a0768_1.data.PreferencesManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { PreferencesManager(context) }
    val scope = rememberCoroutineScope()

    var historyEnabled by remember { mutableStateOf(true) }
    var privateKeyword by remember { mutableStateOf("搜索") }
    var gapPx by remember { mutableStateOf("0") }
    var message by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        historyEnabled = prefs.historyEnabled.first()
        privateKeyword = prefs.privateKeyword.first()
        gapPx = prefs.cropGapPx.first().toString()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置") },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 历史记录开关
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("启用历史记录")
                Switch(
                    checked = historyEnabled,
                    onCheckedChange = {
                        historyEnabled = it
                        scope.launch { prefs.setHistoryEnabled(it) }
                    }
                )
            }

            Divider()

            // 私密入口关键词
            Text("私密文件夹进入关键词", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = privateKeyword,
                onValueChange = { privateKeyword = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("默认：搜索") },
                singleLine = true
            )
            Button(onClick = {
                scope.launch {
                    prefs.setPrivateKeyword(privateKeyword)
                    message = "关键词已保存"
                }
            }) {
                Text("保存关键词")
            }

            Divider()

            // 默认裁剪间距
            Text("长图裁剪默认间距（像素）", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = gapPx,
                onValueChange = { gapPx = it.filter { c -> c.isDigit() } },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("0 表示无间隔") },
                singleLine = true
            )
            Button(onClick = {
                scope.launch {
                    prefs.setCropGapPx(gapPx.toIntOrNull() ?: 0)
                    message = "默认间距已保存"
                }
            }) {
                Text("保存间距")
            }

            message?.let {
                Text(it, color = MaterialTheme.colorScheme.primary)
            }

            Spacer(Modifier.height(24.dp))
            Text(
                "说明：\n" +
                "· 图标长按快捷菜单显示「长图裁剪」「图片拼图」「搜索」\n" +
                "· 点击「搜索」进入搜索界面，输入上方设定的关键词即可进入私密资料\n" +
                "· 私密资料存放在应用私有目录 files/private/ 下，按格式分类",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
            )
        }
    }
}
