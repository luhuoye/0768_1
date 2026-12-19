package com.a0768_1.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

/**
 * 私密资料存放在应用私有目录：
 * Android/data/com.a0768_1/files/private/
 * 按格式分类：images / videos / docs / others
 *
 * 入口：图标长按快捷菜单 → 「搜索」→ 在搜索界面输入设定关键词（默认「搜索」）进入。
 * 不直接在快捷菜单显示私密文件夹名称。
 */
class PrivateVault(private val context: Context) {

    private val root: File
        get() {
            val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "private")
            if (!dir.exists()) dir.mkdirs()
            return dir
        }

    fun categoryDir(category: String): File {
        val dir = File(root, category)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun listCategories(): List<String> = listOf("images", "videos", "docs", "others")

    fun listFiles(category: String): List<File> {
        val dir = categoryDir(category)
        return dir.listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    fun importFile(uri: Uri, mimeType: String?): File? {
        return try {
            val category = when {
                mimeType?.startsWith("image/") == true -> "images"
                mimeType?.startsWith("video/") == true -> "videos"
                mimeType?.contains("pdf") == true ||
                mimeType?.contains("document") == true ||
                mimeType?.contains("text") == true -> "docs"
                else -> "others"
            }
            val ext = when {
                mimeType?.contains("jpeg") == true || mimeType?.contains("jpg") == true -> ".jpg"
                mimeType?.contains("png") == true -> ".png"
                mimeType?.contains("gif") == true -> ".gif"
                mimeType?.contains("webp") == true -> ".webp"
                mimeType?.contains("mp4") == true -> ".mp4"
                mimeType?.contains("pdf") == true -> ".pdf"
                else -> ""
            }
            val name = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                .format(Date()) + "_" + UUID.randomUUID().toString().take(8) + ext
            val dest = File(categoryDir(category), name)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
            dest
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun deleteFile(file: File): Boolean {
        return try {
            file.delete()
        } catch (e: Exception) {
            false
        }
    }

    fun getRootPath(): String = root.absolutePath
}
