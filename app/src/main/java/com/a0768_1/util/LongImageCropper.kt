package com.a0768_1.util

import android.graphics.Bitmap
import android.graphics.Rect
import org.json.JSONObject

/**
 * 长图裁剪工具
 *
 * 模式1：等距框选
 * 1. 用户框选第一个框的大小、形状、位置
 * 2. 框选第二个框，两者之间的距离作为后续所有框的间距
 * 3. 间距也可直接数字输入（像素），不写时默认为 0
 * 4. 按此规则在长图上生成多个框，导出每个框内内容为独立 PNG
 *
 * 「比例盒子」RatioBox：保存框的宽、高、以及相对位置信息，方便下次复用，可设为默认。
 */
object LongImageCropper {

    data class RatioBox(
        val width: Int,
        val height: Int,
        val offsetX: Int = 0,   // 相对起点
        val offsetY: Int = 0,
        val name: String = "默认"
    ) {
        fun toJson(): String = JSONObject().apply {
            put("width", width)
            put("height", height)
            put("offsetX", offsetX)
            put("offsetY", offsetY)
            put("name", name)
        }.toString()

        companion object {
            fun fromJson(json: String): RatioBox? = try {
                val o = JSONObject(json)
                RatioBox(
                    width = o.getInt("width"),
                    height = o.getInt("height"),
                    offsetX = o.optInt("offsetX", 0),
                    offsetY = o.optInt("offsetY", 0),
                    name = o.optString("name", "默认")
                )
            } catch (e: Exception) {
                null
            }
        }
    }

    data class CropFrame(
        val index: Int,
        val rect: Rect
    )

    /**
     * 根据第一个框 + 间距，在长图上生成所有裁剪框。
     * 默认按垂直方向向下排列（适合长图）。
     * 若图片更宽，也可按水平方向。
     *
     * @param imageW 图片宽
     * @param imageH 图片高
     * @param firstRect 第一个框
     * @param gapPx 框与框之间的间距（像素），默认 0
     * @param vertical true=垂直方向（长图常见），false=水平方向
     */
    fun generateFrames(
        imageW: Int,
        imageH: Int,
        firstRect: Rect,
        gapPx: Int = 0,
        vertical: Boolean = true
    ): List<CropFrame> {
        val frames = mutableListOf<CropFrame>()
        var index = 0
        var current = Rect(firstRect)

        while (true) {
            // 检查是否完全在图片内
            if (current.left < 0 || current.top < 0 ||
                current.right > imageW || current.bottom > imageH
            ) break

            frames.add(CropFrame(index, Rect(current)))
            index++

            if (vertical) {
                val nextTop = current.bottom + gapPx
                if (nextTop + current.height() > imageH) break
                current = Rect(
                    current.left,
                    nextTop,
                    current.right,
                    nextTop + current.height()
                )
            } else {
                val nextLeft = current.right + gapPx
                if (nextLeft + current.width() > imageW) break
                current = Rect(
                    nextLeft,
                    current.top,
                    nextLeft + current.width(),
                    current.bottom
                )
            }
        }
        return frames
    }

    /**
     * 从两个框推算间距
     */
    fun gapFromTwoRects(first: Rect, second: Rect, vertical: Boolean = true): Int {
        return if (vertical) {
            (second.top - first.bottom).coerceAtLeast(0)
        } else {
            (second.left - first.right).coerceAtLeast(0)
        }
    }

    /**
     * 导出单个框为 Bitmap
     */
    fun crop(source: Bitmap, rect: Rect): Bitmap {
        val l = rect.left.coerceIn(0, source.width - 1)
        val t = rect.top.coerceIn(0, source.height - 1)
        val w = rect.width().coerceAtMost(source.width - l).coerceAtLeast(1)
        val h = rect.height().coerceAtMost(source.height - t).coerceAtLeast(1)
        return Bitmap.createBitmap(source, l, t, w, h)
    }
}
