package com.a0768_1.util

import java.io.File
import java.util.Locale

/**
 * 根据扩展名判断媒体类型，用于应用内播放。
 * 支持常见：音频、视频、图片、电子书(PDF/TXT)。
 */
object MediaTypeHelper {

    enum class MediaKind {
        AUDIO, VIDEO, IMAGE, EBOOK, UNKNOWN
    }

    private val audioExt = setOf(
        "mp3", "aac", "m4a", "wav", "flac", "ogg", "opus", "wma", "amr", "midi", "mid"
    )
    private val videoExt = setOf(
        "mp4", "mkv", "webm", "3gp", "avi", "mov", "m4v", "ts", "flv", "mpeg", "mpg"
    )
    private val imageExt = setOf(
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif"
    )
    private val ebookExt = setOf(
        "pdf", "txt", "epub", "mobi", "azw", "azw3", "fb2", "rtf", "doc", "docx"
    )

    fun extOf(nameOrPath: String): String {
        val name = nameOrPath.substringAfterLast('/').substringAfterLast('\\')
        return name.substringAfterLast('.', "").lowercase(Locale.ROOT)
    }

    fun kindOf(nameOrPath: String): MediaKind {
        return when (extOf(nameOrPath)) {
            in audioExt -> MediaKind.AUDIO
            in videoExt -> MediaKind.VIDEO
            in imageExt -> MediaKind.IMAGE
            in ebookExt -> MediaKind.EBOOK
            else -> MediaKind.UNKNOWN
        }
    }

    fun kindOf(file: File): MediaKind = kindOf(file.name)

    fun mimeHint(nameOrPath: String): String {
        return when (extOf(nameOrPath)) {
            "mp3" -> "audio/mpeg"
            "aac", "m4a" -> "audio/mp4"
            "wav" -> "audio/wav"
            "flac" -> "audio/flac"
            "ogg", "opus" -> "audio/ogg"
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "3gp" -> "video/3gpp"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "webp" -> "image/webp"
            "bmp" -> "image/bmp"
            "pdf" -> "application/pdf"
            "txt" -> "text/plain"
            "epub" -> "application/epub+zip"
            else -> "*/*"
        }
    }

    fun isPlayable(nameOrPath: String): Boolean =
        kindOf(nameOrPath) != MediaKind.UNKNOWN
}
