package com.a0768_1.ui.search

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.a0768_1.ui.theme.AppTheme

/**
 * 从图标快捷菜单「搜索」进入。
 * 在搜索框输入设定的私密关键词（默认「搜索」）后可进入私密文件夹。
 */
class SearchActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SearchScreen(
                        onBack = { finish() },
                        onEnterPrivate = {
                            // 启动私密界面
                            startActivity(
                                android.content.Intent(
                                    this,
                                    com.a0768_1.ui.privatevault.PrivateVaultActivity::class.java
                                )
                            )
                        }
                    )
                }
            }
        }
    }
}
