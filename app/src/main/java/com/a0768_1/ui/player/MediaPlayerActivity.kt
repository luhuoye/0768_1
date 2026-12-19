package com.a0768_1.ui.player

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.a0768_1.ui.theme.AppTheme

/**
 * 应用内媒体播放器。
 * 不使用前台服务 / 后台播放：离开界面或退出应用即停止，需重新打开。
 */
class MediaPlayerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val uriString = intent.getStringExtra(EXTRA_URI)
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "播放"
        val path = intent.getStringExtra(EXTRA_PATH)
        if (uriString.isNullOrBlank() && path.isNullOrBlank()) {
            finish()
            return
        }
        val uri = when {
            !uriString.isNullOrBlank() -> Uri.parse(uriString)
            !path.isNullOrBlank() -> Uri.fromFile(java.io.File(path))
            else -> null
        }
        if (uri == null) {
            finish()
            return
        }
        setContent {
            AppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MediaPlayerScreen(
                        uri = uri,
                        title = title,
                        filePath = path,
                        onBack = { finish() }
                    )
                }
            }
        }
    }

    companion object {
        const val EXTRA_URI = "uri"
        const val EXTRA_TITLE = "title"
        const val EXTRA_PATH = "path"
    }
}
