package com.a0768_1.ui.crop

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Save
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
import com.a0768_1.util.LongImageCropper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LongImageCropScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val historyRepo = remember { HistoryRepository(context) }
    val prefs = remember { PreferencesManager(context) }

    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var gapPx by remember { mutableStateOf("0") }
    var vertical by remember { mutableStateOf(true) }
    var frames by remember { mutableStateOf<List<LongImageCropper.CropFrame>>(emptyList()) }
    var selectStart by remember { mutableStateOf<Offset?>(null) }
    var selectEnd by remember { mutableStateOf<Offset?>(null) }
    var firstRect by remember { mutableStateOf<Rect?>(null) }
    var imageSize by remember { mutableStateOf(IntSize.Zero) }
    var status by remember { mutableStateOf("") }
    var ratioBoxName by remember { mutableStateOf("默认") }
    var savedRatioBoxes by remember { mutableStateOf(listOf<LongImageCropper.RatioBox>()) }

    LaunchedEffect(Unit) {
        gapPx = prefs.cropGapPx.first().toString()
        prefs.defaultRatioBoxJson.first()?.let { json ->
            LongImageCropper.RatioBox.fromJson(json)?.let {
                savedRatioBoxes = listOf(it)
            }
        }
    }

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
                frames = emptyList()
                firstRect = null
                selectStart = null
                selectEnd = null
            }
        }
    }

    fun viewToImageRect(start: Offset, end: Offset, bmp: Bitmap, viewSize: IntSize): Rect {
        val scaleX = bmp.width.toFloat() / viewSize.width
        val scaleY = bmp.height.toFloat() / viewSize.height
        val l = (minOf(start.x, end.x) * scaleX).toInt().coerceIn(0, bmp.width)
        val t = (minOf(start.y, end.y) * scaleY).toInt().coerceIn(0, bmp.height)
        val r = (maxOf(start.x, end.x) * scaleX).toInt().coerceIn(0, bmp.width)
        val b = (maxOf(start.y, end.y) * scaleY).toInt().coerceIn(0, bmp.height)
        return Rect(l, t, r, b)
    }

    fun generateFromFirst() {
        val src = sourceBitmap ?: run { status = "请先选择长图"; return }
        val rect = firstRect ?: run { status = "请先框选第一个框"; return }
        val gap = gapPx.toIntOrNull()?.coerceAtLeast(0) ?: 0
        frames = LongImageCropper.generateFrames(
            imageW = src.width,
            imageH = src.height,
            firstRect = rect,
            gapPx = gap,
            vertical = vertical
        )
        status = "生成 ${frames.size} 个裁剪框（间距 ${gap}px）"
    }

    fun saveRatioBox() {
        val rect = firstRect ?: run { status = "请先框选第一个框"; return }
        val box = LongImageCropper.RatioBox(
            width = rect.width(),
            height = rect.height(),
            offsetX = rect.left,
            offsetY = rect.top,
            name = ratioBoxName.ifBlank { "默认" }
        )
        scope.launch {
            prefs.setDefaultRatioBox(box.toJson())
            savedRatioBoxes = listOf(box)
            status = "比例盒子「${box.name}」已保存为默认"
        }
    }

    fun applyRatioBox(box: LongImageCropper.RatioBox) {
        val src = sourceBitmap ?: return
        val r = Rect(
            box.offsetX.coerceIn(0, src.width),
            box.offsetY.coerceIn(0, src.height),
            (box.offsetX + box.width).coerceIn(0, src.width),
            (box.offsetY + box.height).coerceIn(0, src.height)
        )
        firstRect = r
        status = "已应用比例盒子「${box.name}」 ${r.width()}x${r.height()}"
    }

    fun exportFrames() {
        val src = sourceBitmap ?: return
        if (frames.isEmpty()) {
            status = "没有可导出的框"
            return
        }
        scope.launch {
            val dir = withContext(Dispatchers.IO) {
                val d = File(context.getExternalFilesDir(null), "crop_export")
                if (!d.exists()) d.mkdirs()
                frames.forEach { frame ->
                    val bmp = LongImageCropper.crop(src, frame.rect)
                    val f = File(d, "crop_${String.format("%03d", frame.index)}.png")
                    FileOutputStream(f).use { out ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                    }
                    bmp.recycle()
                }
                d
            }
            status = "已导出 ${frames.size} 张PNG到 ${dir.absolutePath}"
            if (prefs.historyEnabled.first()) {
                historyRepo.add(
                    type = "crop",
                    title = "长图裁剪 · ${frames.size}张",
                    path = dir.absolutePath,
                    extra = "gap=$gapPx vertical=$vertical"
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("长图裁剪") },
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
            Button(
                onClick = { pickImage.launch("image/*") },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Image, null)
                Spacer(Modifier.width(8.dp))
                Text("选择长图")
            }

            sourceBitmap?.let { bmp ->
                Text("图片尺寸：${bmp.width} × ${bmp.height}", style = MaterialTheme.typography.bodySmall)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .border(1.dp, Color.Gray)
                        .onSizeChanged { imageSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { selectStart = it; selectEnd = it },
                                onDrag = { change, _ -> selectEnd = change.position },
                                onDragEnd = {
                                    if (selectStart != null && selectEnd != null && imageSize.width > 0) {
                                        firstRect = viewToImageRect(selectStart!!, selectEnd!!, bmp, imageSize)
                                        status = "第一个框：${firstRect!!.width()}×${firstRect!!.height()} @(${firstRect!!.left},${firstRect!!.top})"
                                    }
                                }
                            )
                        }
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    Text(
                        "拖动框选第一个框的位置与大小",
                        color = Color.Red,
                        modifier = Modifier.align(Alignment.TopStart).padding(4.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = gapPx,
                    onValueChange = { gapPx = it.filter { c -> c.isDigit() } },
                    label = { Text("框间距(px，默认0)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                FilterChip(
                    selected = vertical,
                    onClick = { vertical = true },
                    label = { Text("垂直") }
                )
                FilterChip(
                    selected = !vertical,
                    onClick = { vertical = false },
                    label = { Text("水平") }
                )
            }

            // 比例盒子
            Text("比例盒子", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = ratioBoxName,
                    onValueChange = { ratioBoxName = it },
                    label = { Text("名称") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(onClick = { saveRatioBox() }) {
                    Icon(Icons.Default.Save, null)
                    Spacer(Modifier.width(4.dp))
                    Text("保存为默认")
                }
            }
            savedRatioBoxes.forEach { box ->
                AssistChip(
                    onClick = { applyRatioBox(box) },
                    label = { Text("${box.name}: ${box.width}×${box.height}") }
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { generateFromFirst() }, modifier = Modifier.weight(1f)) {
                    Text("生成裁剪框")
                }
                OutlinedButton(onClick = { exportFrames() }, modifier = Modifier.weight(1f)) {
                    Text("导出PNG")
                }
            }

            if (status.isNotEmpty()) {
                Text(status, style = MaterialTheme.typography.bodyMedium)
            }

            if (frames.isNotEmpty()) {
                Text("将导出 ${frames.size} 张图片", style = MaterialTheme.typography.titleSmall)
                frames.take(5).forEach { f ->
                    Text(
                        "框${f.index}: (${f.rect.left},${f.rect.top}) ${f.rect.width()}×${f.rect.height()}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (frames.size > 5) Text("… 共 ${frames.size} 个")
            }
        }
    }
}
