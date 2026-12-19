package com.a0768_1.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.min

/**
 * 拼图引擎，支持两种模式：
 *
 * 模式1 - 图片适配拼图块：
 *   用户在图片上框选一个矩形区域，然后按指定行列把该区域切成拼图块。
 *   拼图块大小由框选区域 + 行列数决定。
 *
 * 模式2 - 拼图块适配图片：
 *   内部拼图块大小固定（用户指定宽高），
 *   四边拼图块根据剩余图片区域调整大小。
 *   最左与最右拼图块大小形状相同，最上与最下拼图块大小形状相同。
 */
object PuzzleEngine {

    data class Piece(
        val row: Int,
        val col: Int,
        val bitmap: Bitmap,
        val srcRect: Rect,   // 在原图中的区域
        val isEdgeLeft: Boolean = false,
        val isEdgeRight: Boolean = false,
        val isEdgeTop: Boolean = false,
        val isEdgeBottom: Boolean = false
    )

    /**
     * 模式1：图片适配拼图块
     * @param source 原图
     * @param selectRect 用户在图片上框选的区域（像素坐标）
     * @param rows 行数
     * @param cols 列数
     */
    fun mode1ImageFitsPieces(
        source: Bitmap,
        selectRect: Rect,
        rows: Int,
        cols: Int
    ): List<Piece> {
        require(rows > 0 && cols > 0)
        val w = selectRect.width()
        val h = selectRect.height()
        val pieceW = w / cols
        val pieceH = h / rows
        val pieces = mutableListOf<Piece>()

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val left = selectRect.left + c * pieceW
                val top = selectRect.top + r * pieceH
                val right = if (c == cols - 1) selectRect.right else left + pieceW
                val bottom = if (r == rows - 1) selectRect.bottom else top + pieceH
                val rect = Rect(left, top, right, bottom)
                val pieceBmp = Bitmap.createBitmap(
                    source,
                    rect.left.coerceIn(0, source.width - 1),
                    rect.top.coerceIn(0, source.height - 1),
                    rect.width().coerceAtLeast(1),
                    rect.height().coerceAtLeast(1)
                )
                pieces.add(
                    Piece(
                        row = r, col = c, bitmap = pieceBmp, srcRect = rect,
                        isEdgeLeft = c == 0, isEdgeRight = c == cols - 1,
                        isEdgeTop = r == 0, isEdgeBottom = r == rows - 1
                    )
                )
            }
        }
        return pieces
    }

    /**
     * 模式2：拼图块适配图片
     * 内部块固定大小 fixedPieceW x fixedPieceH
     * 四边块根据剩余区域调整，左右对称，上下对称。
     *
     * 计算方式：
     * - 先尽量用固定大小铺满中间
     * - 剩余宽度均分给左右两边（保证左右块相同）
     * - 剩余高度均分给上下两边（保证上下块相同）
     */
    fun mode2PiecesFitImage(
        source: Bitmap,
        fixedPieceW: Int,
        fixedPieceH: Int
    ): List<Piece> {
        require(fixedPieceW > 0 && fixedPieceH > 0)
        val imgW = source.width
        val imgH = source.height

        // 计算中间能放下多少完整块
        val innerCols = floor(imgW.toDouble() / fixedPieceW).toInt().coerceAtLeast(0)
        val innerRows = floor(imgH.toDouble() / fixedPieceH).toInt().coerceAtLeast(0)

        val usedW = innerCols * fixedPieceW
        val usedH = innerRows * fixedPieceH
        val remainW = imgW - usedW
        val remainH = imgH - usedH

        // 左右边宽度（相同），若剩余为奇数则一边多1像素
        val edgeW = remainW / 2
        val extraW = remainW % 2   // 给右边
        // 上下边高度（相同）
        val edgeH = remainH / 2
        val extraH = remainH % 2   // 给下边

        val hasLeftRight = edgeW > 0 || extraW > 0
        val hasTopBottom = edgeH > 0 || extraH > 0

        val totalCols = innerCols + if (hasLeftRight) 2 else 0
        val totalRows = innerRows + if (hasTopBottom) 2 else 0

        val pieces = mutableListOf<Piece>()

        // 列起点与宽度
        val colStarts = mutableListOf<Int>()
        val colWidths = mutableListOf<Int>()
        var x = 0
        if (hasLeftRight) {
            colStarts.add(x)
            colWidths.add(edgeW)
            x += edgeW
        }
        repeat(innerCols) {
            colStarts.add(x)
            colWidths.add(fixedPieceW)
            x += fixedPieceW
        }
        if (hasLeftRight) {
            colStarts.add(x)
            colWidths.add(edgeW + extraW)
        }

        // 行起点与高度
        val rowStarts = mutableListOf<Int>()
        val rowHeights = mutableListOf<Int>()
        var y = 0
        if (hasTopBottom) {
            rowStarts.add(y)
            rowHeights.add(edgeH)
            y += edgeH
        }
        repeat(innerRows) {
            rowStarts.add(y)
            rowHeights.add(fixedPieceH)
            y += fixedPieceH
        }
        if (hasTopBottom) {
            rowStarts.add(y)
            rowHeights.add(edgeH + extraH)
        }

        for (r in 0 until totalRows) {
            for (c in 0 until totalCols) {
                val left = colStarts[c]
                val top = rowStarts[r]
                val w = colWidths[c]
                val h = rowHeights[r]
                if (w <= 0 || h <= 0) continue
                val rect = Rect(left, top, left + w, top + h)
                val pieceBmp = Bitmap.createBitmap(
                    source,
                    left.coerceIn(0, imgW - 1),
                    top.coerceIn(0, imgH - 1),
                    w.coerceAtMost(imgW - left).coerceAtLeast(1),
                    h.coerceAtMost(imgH - top).coerceAtLeast(1)
                )
                pieces.add(
                    Piece(
                        row = r, col = c, bitmap = pieceBmp, srcRect = rect,
                        isEdgeLeft = c == 0,
                        isEdgeRight = c == totalCols - 1,
                        isEdgeTop = r == 0,
                        isEdgeBottom = r == totalRows - 1
                    )
                )
            }
        }
        return pieces
    }

    /** 将拼图块按行列重新拼成一张图（用于预览） */
    fun reassemble(pieces: List<Piece>): Bitmap? {
        if (pieces.isEmpty()) return null
        val maxR = pieces.maxOf { it.row }
        val maxC = pieces.maxOf { it.col }
        val totalW = pieces.filter { it.row == 0 }.sumOf { it.bitmap.width }
        val totalH = pieces.filter { it.col == 0 }.sumOf { it.bitmap.height }
        val result = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        var y = 0
        for (r in 0..maxR) {
            var x = 0
            var rowH = 0
            for (c in 0..maxC) {
                val p = pieces.find { it.row == r && it.col == c } ?: continue
                canvas.drawBitmap(p.bitmap, x.toFloat(), y.toFloat(), null)
                x += p.bitmap.width
                rowH = p.bitmap.height
            }
            y += rowH
        }
        return result
    }
}
