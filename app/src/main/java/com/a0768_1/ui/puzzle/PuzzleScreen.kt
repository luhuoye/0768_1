package com.a0768_1.ui.puzzle

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.a0768_1.data.HistoryRepository
import com.a0768_1.data.PreferencesManager
import com.a0768_1.util.PuzzleEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val historyRepo = remember { HistoryRepository(context) }
    val prefs = remember { PreferencesManager(context) }

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var mode by remember { mutableIntStateOf(1) } // 1 or 2
    var rows by remember { mutableStateOf("3") }
    var cols by remember { mutableStateOf("3") }
    var fixedW by remember { mutableStateOf("200") }
    var fixedH by remember { mutableStateOf("200") }
    var pieces by remember { mutableStateOf<List<PuzzleEngine.Piece>>(emptyList()) }
    var selectStart by remember { mutableStateOf<Offset?>(null) }
    var selectEnd by remember { mutableStateOf<Offset?>(null) }
    var imageSize by remember { mutableStateOf(IntSize.Zero) }
    var status by remember { mutableStateOf("") }

    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(it)?.use {
                        BitmapFactory.decodeStream(it)
                    }
                }
                sourceBitmap = bmp
                pieces = emptyList()
                selectStart = null
                selectEnd = null
            }
        }
    }

    fun runPuzzle() {
        val src = sourceBitmap ?: run {
            status = "请先选择图片"
            return
        }
        scope.launch {
            status = "处理中…"
            val result = withContext(Dispatchers.Default) {
                when (mode) {
                    1 -> {
                        // 框选区域；若未框选则使用整图
                        val rect = if (selectStart != null && selectEnd != null && imageSize.width > 0) {
                            val scaleX = src.width.toFloat() / imageSize.width
                            val scaleY = src.height.toFloat() / imageSize.height
                            val l = (minOf(selectStart!!.x, selectEnd!!.x) * scaleX).toInt().coerceIn(0, src.width)
                            val t = (minOf(selectStart!!.y, selectEnd!!.y) * scaleY).toInt().coerceIn(0, src.height)
                            val r = (maxOf(selectStart!!.x, selectEnd!!.x) * scaleX).toInt().coerceIn(0, src.width)
                            val b = (maxOf(selectStart!!.y, selectEnd!!.y) * scaleY).toInt().coerceIn(0, src.height)
                            Rect(l, t, r, b)
                        } else {
                            Rect(0, 0, src.width, src.height)
                        }
                        val r = rows.toIntOrNull()?.coerceAtLeast(1) ?: 3
                        val c = cols.toIntOrNull()?.coerceAtLeast(1) ?: 3
                        PuzzleEngine.mode1ImageFitsPieces(src, rect, r, c)
                    }
                    else -> {
                        val fw = fixedW.toIntOrNull()?.coerceAtLeast(10) ?: 200
                        val fh = fixedH.toIntOrNull()?.coerceAtLeast(10) ?: 200
                        PuzzleEngine.mode2PiecesFitImage(src, fw, fh)
                    }
                }
            }
            pieces = result
            status = "共生成 ${result.size} 块拼图"

            // 历史
            if (prefs.historyEnabled.first()) {
                historyRepo.add(
                    type = "puzzle",
                    title = "拼图模式$mode · ${result.size}块",
                    extra = if (mode == 1) "rows=$rows cols=$cols" else "fixed=${fixedW}x${fixedH}"
                )
            }
        }
    }

    fun exportPieces() {
        if (pieces.isEmpty()) {
            status = "没有可导出的拼图块"
            return
        }
        scope.launch {
            withContext(Dispatchers.IO) {
                val dir = File(context.getExternalFilesDir(null), "puzzle_export")
                if (!dir.exists()) dir.mkdirs()
                pieces.forEachIndexed { i, p ->
                    val f = File(dir, "piece_${p.row}_${p.col}.png")
                    FileOutputStream(f).use { out ->
                        p.bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                }
            }
            status = "已导出到应用私有目录 puzzle_export/"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("图片拼图") },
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 模式选择
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    label = { Text("模式1：图片适配拼图块") }
                )
                FilterChip(
                    selected = mode == 2,
                    onClick = { mode = 2 },
                    label = { Text("模式2：拼图块适配图片") }
                )
            }

            Button(
                onClick = { pickImage.launch("image/*") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Image, null)
                Spacer(Modifier.width(8.dp))
                Text("选择图片")
            }

            sourceBitmap?.let { bmp ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .border(1.dp, Color.Gray)
                        .onSizeChanged { imageSize = it }
                        .pointerInput(Unit) {
                            if (mode == 1) {
                                detectDragGestures(
                                    onDragStart = { selectStart = it; selectEnd = it },
                                    onDrag = { change, _ ->
                                        selectEnd = change.position
                                    }
                                )
                            }
                        }
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    // 简单框选提示
                    if (mode == 1 && selectStart != null && selectEnd != null) {
                        Text(
                            "已框选区域（拖动绘制）",
                            color = Color.Red,
                            modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                        )
                    }
                }
            }

            if (mode == 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rows, onValueChange = { rows = it.filter { c -> c.isDigit() } },
                        label = { Text("行数") }, modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = cols, onValueChange = { cols = it.filter { c -> c.isDigit() } },
                        label = { Text("列数") }, modifier = Modifier.weight(1f), singleLine = true
                    )
                }
                Text(
                    "在图片上拖动框选区域；不框选则使用整图。",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fixedW, onValueChange = { fixedW = it.filter { c -> c.isDigit() } },
                        label = { Text("内部块宽(px)") }, modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        value = fixedH, onValueChange = { fixedH = it.filter { c -> c.isDigit() } },
                        label = { Text("内部块高(px)") }, modifier = Modifier.weight(1f), singleLine = true
                    )
                }
                Text(
                    "内部块大小固定；四边块根据剩余区域调整，左右相同、上下相同。",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { runPuzzle() }, modifier = Modifier.weight(1f)) {
                    Text("生成拼图")
                }
                OutlinedButton(onClick = { exportPieces() }, modifier = Modifier.weight(1f)) {
                    Text("导出PNG")
                }
            }

            if (status.isNotEmpty()) {
                Text(status, style = MaterialTheme.typography.bodyMedium)
            }

            if (pieces.isNotEmpty()) {
                Text("拼图块预览（${pieces.size}）", style = MaterialTheme.typography.titleSmall)
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(80.dp),
                    modifier = Modifier.height(300.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(pieces) { p ->
                        Image(
                            bitmap = p.bitmap.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .size(80.dp)
                                .border(1.dp, Color.LightGray),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }
    }
}
