package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.tools.ImageAndFileTools
import com.example.tools.ImageFormatOption
import com.example.tools.ManagedFileItem
import com.example.tools.ProcessedFileResult
import com.example.tools.QrTools
import com.example.tools.StickerShape
import com.example.ui.components.CyberBackground
import com.example.ui.components.CyberBadge
import com.example.ui.components.CyberEmptyState
import com.example.ui.components.CyberTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonButton
import com.example.ui.components.NeonOutlinedButton
import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberDeepNavy
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.ToolsAndCommandsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors

private enum class ImageToolMode(val title: String) {
    COMPRESS("Compressor"),
    RESIZE("Resizer"),
    CONVERT("Converter"),
    STICKER("Sticker Maker"),
    PDF("Image to PDF")
}

@Composable
fun ImageToolsScreen(
    viewModel: ToolsAndCommandsViewModel,
    onBack: () -> Unit,
    onOpenPdfViewer: (File) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeMode by remember { mutableStateOf(ImageToolMode.COMPRESS) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var multiUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var quality by remember { mutableFloatStateOf(75f) }
    var formatOption by remember { mutableStateOf(ImageFormatOption.JPEG) }
    var targetW by remember { mutableStateOf("1080") }
    var targetH by remember { mutableStateOf("1080") }
    var keepAspect by remember { mutableStateOf(true) }
    var stickerShape by remember { mutableStateOf(StickerShape.ROUNDED) }
    var stickerCaption by remember { mutableStateOf("") }
    var stickerNeonBorder by remember { mutableStateOf(true) }

    var isProcessing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ProcessedFileResult?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val singlePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedUri = uri
            result = null
            errorMsg = null
            scope.launch {
                previewBitmap = ImageAndFileTools.loadBitmapFromUri(context, uri, maxDim = 900)
            }
        }
    }

    val multiPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        if (uris.isNotEmpty()) {
            multiUris = uris
            result = null
            errorMsg = null
        }
    }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CyberTopBar(title = "Image & Sticker Studio", subtitle = "Zero-Permission Photo Picker", onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ImageToolMode.entries.forEach { mode ->
                            FilterChip(
                                selected = activeMode == mode,
                                onClick = {
                                    activeMode = mode
                                    result = null
                                    errorMsg = null
                                },
                                label = { Text(mode.title) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NeonCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = NeonCyan
                                )
                            )
                        }
                    }
                }

                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        if (activeMode == ImageToolMode.PDF) {
                            NeonOutlinedButton(
                                text = if (multiUris.isEmpty()) "Select Images for PDF" else "${multiUris.size} Image(s) Selected",
                                icon = Icons.Default.PictureAsPdf,
                                onClick = {
                                    multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("image_to_pdf_pick_button")
                            )
                            Spacer(Modifier.height(12.dp))
                            NeonButton(
                                text = if (isProcessing) "Generating PDF..." else "Create PDF Document",
                                enabled = !isProcessing && multiUris.isNotEmpty(),
                                onClick = {
                                    scope.launch {
                                        isProcessing = true
                                        errorMsg = null
                                        val res = ImageAndFileTools.imagesToPdf(context, multiUris)
                                        isProcessing = false
                                        res.fold(
                                            onSuccess = {
                                                result = it
                                                viewModel.recordToolStat("IMAGE_TOOL", "IMAGE_TO_PDF")
                                            },
                                            onFailure = { errorMsg = it.localizedMessage }
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("image_to_pdf_run_button")
                            )
                        } else {
                            NeonOutlinedButton(
                                text = if (selectedUri == null) "Pick Photo from Gallery" else "Change Selected Photo",
                                icon = Icons.Default.Image,
                                onClick = {
                                    singlePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("image_tool_pick_button")
                            )
                            previewBitmap?.let { bmp ->
                                Spacer(Modifier.height(10.dp))
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Selected image preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, CyberBorder, RoundedCornerShape(14.dp))
                                )
                            }
                            Spacer(Modifier.height(12.dp))

                            when (activeMode) {
                                ImageToolMode.COMPRESS -> {
                                    Text("Quality: ${quality.toInt()}%", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                                    Slider(
                                        value = quality,
                                        onValueChange = { quality = it },
                                        valueRange = 10f..100f,
                                        colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                                    )
                                    FormatChipsRow(selected = formatOption, onSelect = { formatOption = it })
                                }
                                ImageToolMode.CONVERT -> {
                                    Text("Target Output Format", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                                    Spacer(Modifier.height(6.dp))
                                    FormatChipsRow(selected = formatOption, onSelect = { formatOption = it })
                                }
                                ImageToolMode.RESIZE -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedTextField(
                                            value = targetW,
                                            onValueChange = { targetW = it.filter(Char::isDigit) },
                                            label = { Text("Width px") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            colors = cyberTextFieldColors()
                                        )
                                        OutlinedTextField(
                                            value = targetH,
                                            onValueChange = { targetH = it.filter(Char::isDigit) },
                                            label = { Text("Height px") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f),
                                            colors = cyberTextFieldColors()
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Keep Aspect Ratio", color = TextSecondary)
                                        Switch(checked = keepAspect, onCheckedChange = { keepAspect = it })
                                    }
                                }
                                ImageToolMode.STICKER -> {
                                    Text("Sticker Shape (512×512 PNG)", style = MaterialTheme.typography.titleMedium, color = NeonCyan)
                                    Spacer(Modifier.height(6.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StickerShape.entries.forEach { shape ->
                                            FilterChip(
                                                selected = stickerShape == shape,
                                                onClick = { stickerShape = shape },
                                                label = { Text(shape.label) }
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = stickerCaption,
                                        onValueChange = { stickerCaption = it },
                                        label = { Text("Optional Sticker Caption") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = cyberTextFieldColors()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Neon Cyber Border", color = TextSecondary)
                                        Switch(checked = stickerNeonBorder, onCheckedChange = { stickerNeonBorder = it })
                                    }
                                }
                                ImageToolMode.PDF -> Unit
                            }

                            Spacer(Modifier.height(12.dp))
                            NeonButton(
                                text = if (isProcessing) "Processing..." else "Run ${activeMode.title}",
                                enabled = !isProcessing && selectedUri != null,
                                onClick = {
                                    val uri = selectedUri ?: return@NeonButton
                                    scope.launch {
                                        isProcessing = true
                                        errorMsg = null
                                        val res = when (activeMode) {
                                            ImageToolMode.COMPRESS -> ImageAndFileTools.compressOrConvertImage(context, uri, formatOption, quality.toInt(), "compressed")
                                            ImageToolMode.CONVERT -> ImageAndFileTools.compressOrConvertImage(context, uri, formatOption, 95, "converted")
                                            ImageToolMode.RESIZE -> ImageAndFileTools.resizeImage(
                                                context,
                                                uri,
                                                targetW.toIntOrNull() ?: 1080,
                                                targetH.toIntOrNull() ?: 1080,
                                                keepAspect
                                            )
                                            ImageToolMode.STICKER -> ImageAndFileTools.createSticker(
                                                context,
                                                uri,
                                                stickerShape,
                                                stickerCaption,
                                                stickerNeonBorder
                                            )
                                            ImageToolMode.PDF -> Result.failure(IllegalStateException("Handled separately"))
                                        }
                                        isProcessing = false
                                        res.fold(
                                            onSuccess = {
                                                result = it
                                                viewModel.recordToolStat("IMAGE_TOOL", activeMode.name)
                                            },
                                            onFailure = { errorMsg = it.localizedMessage }
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("image_tool_run_button")
                            )
                        }
                    }
                }

                errorMsg?.let { err ->
                    item {
                        GlassCard(borderColor = StatusError, modifier = Modifier.fillMaxWidth()) {
                            Text(err, color = StatusError, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                result?.let { out ->
                    item {
                        GlassCard(borderColor = StatusSuccess, modifier = Modifier.fillMaxWidth()) {
                            Text("Export Complete", style = MaterialTheme.typography.titleMedium, color = StatusSuccess)
                            Spacer(Modifier.height(4.dp))
                            Text("File: ${out.file.name}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                            Text(
                                "Output Size: ${ImageAndFileTools.formatFileSize(out.outputBytes)} (${out.width}×${out.height})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            if (out.originalBytes > 0) {
                                Text(
                                    "Original Size: ${ImageAndFileTools.formatFileSize(out.originalBytes)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                NeonButton(
                                    text = "Share File",
                                    icon = Icons.Default.Share,
                                    onClick = { ImageAndFileTools.shareFile(context, out.file, out.mimeType) },
                                    modifier = Modifier.weight(1f)
                                )
                                if (out.mimeType == "application/pdf") {
                                    NeonOutlinedButton(
                                        text = "View PDF",
                                        icon = Icons.Default.PictureAsPdf,
                                        onClick = { onOpenPdfViewer(out.file) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatChipsRow(
    selected: ImageFormatOption,
    onSelect: (ImageFormatOption) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ImageFormatOption.entries.forEach { opt ->
            FilterChip(
                selected = selected == opt,
                onClick = { onSelect(opt) },
                label = { Text(opt.label) }
            )
        }
    }
}

@Composable
fun QrAndPdfScreen(
    viewModel: ToolsAndCommandsViewModel,
    initialPdfFile: File? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(if (initialPdfFile != null) 2 else 0) }

    // QR Generator
    var qrInput by remember { mutableStateOf("https://github.com") }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var qrSavedNotice by remember { mutableStateOf<String?>(null) }

    // QR Scanner
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var scannedText by remember { mutableStateOf<String?>(null) }
    var scannerActive by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) scannerActive = true
    }

    val qrImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = ImageAndFileTools.loadBitmapFromUri(context, uri, maxDim = 1200)
                val decoded = bmp?.let { QrTools.decodeQrFromBitmap(it) }
                scannedText = decoded ?: "No QR code detected in selected image."
            }
        }
    }

    // PDF Viewer
    var currentPdfFile by remember { mutableStateOf(initialPdfFile) }
    var pdfPageCount by remember { mutableIntStateOf(0) }
    var pdfPageIndex by remember { mutableIntStateOf(0) }
    var pdfPageBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pdfError by remember { mutableStateOf<String?>(null) }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val tempFile = File(context.cacheDir, "opened_view_${System.currentTimeMillis()}.pdf")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                    }
                    tempFile
                }.onSuccess { file ->
                    withContext(Dispatchers.Main) {
                        currentPdfFile = file
                        pdfPageIndex = 0
                        pdfError = null
                    }
                }.onFailure { err ->
                    withContext(Dispatchers.Main) { pdfError = err.localizedMessage }
                }
            }
        }
    }

    LaunchedEffect(currentPdfFile, pdfPageIndex) {
        val file = currentPdfFile ?: return@LaunchedEffect
        withContext(Dispatchers.IO) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val count = renderer.pageCount
                        val safeIdx = pdfPageIndex.coerceIn(0, (count - 1).coerceAtLeast(0))
                        renderer.openPage(safeIdx).use { page ->
                            val bmp = Bitmap.createBitmap(
                                (page.width * 2).coerceAtMost(1800),
                                (page.height * 2).coerceAtMost(2400),
                                Bitmap.Config.ARGB_8888
                            )
                            bmp.eraseColor(android.graphics.Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            count to bmp
                        }
                    }
                }
            }.onSuccess { (count, bmp) ->
                withContext(Dispatchers.Main) {
                    pdfPageCount = count
                    pdfPageBitmap = bmp
                    pdfError = null
                }
            }.onFailure { err ->
                withContext(Dispatchers.Main) {
                    pdfError = "Unable to render PDF: ${err.localizedMessage}"
                }
            }
        }
    }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CyberTopBar(title = "QR & PDF Studio", onBack = onBack)
            TabRow(selectedTabIndex = selectedTab, containerColor = CyberDeepNavy, contentColor = NeonCyan) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("QR Gen") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("QR Scan") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("PDF Viewer") })
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = qrInput,
                                    onValueChange = { qrInput = it },
                                    label = { Text("Text, URL, or Command to encode") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("qr_gen_input"),
                                    colors = cyberTextFieldColors()
                                )
                                Spacer(Modifier.height(10.dp))
                                NeonButton(
                                    text = "Generate QR Code",
                                    icon = Icons.Default.QrCode2,
                                    enabled = qrInput.isNotBlank(),
                                    onClick = {
                                        QrTools.generateQrBitmap(qrInput).onSuccess {
                                            qrBitmap = it
                                            qrSavedNotice = null
                                            viewModel.recordToolStat("QR_TOOL", "GENERATE")
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("qr_gen_button")
                                )
                            }
                        }
                        qrBitmap?.let { bmp ->
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Generated QR code",
                                        modifier = Modifier
                                            .size(220.dp)
                                            .align(Alignment.CenterHorizontally)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color.White)
                                            .padding(8.dp)
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        NeonButton(
                                            text = "Save PNG",
                                            onClick = {
                                                scope.launch {
                                                    QrTools.saveQrBitmap(context, bmp).onSuccess { saved ->
                                                        qrSavedNotice = "Saved to File Manager: ${saved.name}"
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                        NeonOutlinedButton(
                                            text = "Share QR",
                                            icon = Icons.Default.Share,
                                            onClick = {
                                                scope.launch {
                                                    QrTools.saveQrBitmap(context, bmp).onSuccess { saved ->
                                                        ImageAndFileTools.shareFile(context, saved, "image/png")
                                                    }
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    qrSavedNotice?.let {
                                        Spacer(Modifier.height(8.dp))
                                        Text(it, color = StatusSuccess, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("CameraX & Gallery QR Scanner", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    NeonButton(
                                        text = if (scannerActive) "Scanner Active" else "Scan with Camera",
                                        icon = Icons.Default.CameraAlt,
                                        onClick = {
                                            if (hasCameraPermission) {
                                                scannerActive = !scannerActive
                                            } else {
                                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("qr_camera_button")
                                    )
                                    NeonOutlinedButton(
                                        text = "From Image",
                                        icon = Icons.Default.Image,
                                        onClick = {
                                            qrImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        if (scannerActive && hasCameraPermission) {
                            item {
                                val executor = remember { Executors.newSingleThreadExecutor() }
                                DisposableEffect(Unit) {
                                    onDispose { executor.shutdown() }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(280.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .border(2.dp, NeonCyan, RoundedCornerShape(18.dp))
                                ) {
                                    AndroidView(
                                        factory = { ctx ->
                                            val previewView = PreviewView(ctx)
                                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                            cameraProviderFuture.addListener({
                                                val cameraProvider = cameraProviderFuture.get()
                                                val preview = Preview.Builder().build().also {
                                                    it.surfaceProvider = previewView.surfaceProvider
                                                }
                                                val analysis = ImageAnalysis.Builder()
                                                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                                    .build()
                                                    .also { analyzer ->
                                                        analyzer.setAnalyzer(executor) { proxy ->
                                                            val code = QrTools.decodeQrFromImageProxy(proxy)
                                                            proxy.close()
                                                            if (!code.isNullOrBlank()) {
                                                                scannedText = code
                                                                scannerActive = false
                                                            }
                                                        }
                                                    }
                                                runCatching {
                                                    cameraProvider.unbindAll()
                                                    cameraProvider.bindToLifecycle(
                                                        lifecycleOwner,
                                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                                        preview,
                                                        analysis
                                                    )
                                                }
                                            }, ContextCompat.getMainExecutor(ctx))
                                            previewView
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }

                        scannedText?.let { code ->
                            item {
                                GlassCard(borderColor = StatusSuccess, modifier = Modifier.fillMaxWidth()) {
                                    Text("Decoded Result", style = MaterialTheme.typography.titleMedium, color = StatusSuccess)
                                    Spacer(Modifier.height(6.dp))
                                    Text(code, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                    Spacer(Modifier.height(8.dp))
                                    NeonOutlinedButton(
                                        text = "Copy Text",
                                        icon = Icons.Default.ContentCopy,
                                        onClick = { clipboard.setText(AnnotatedString(code)) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        } ?: if (!scannerActive) {
                            item {
                                CyberEmptyState(
                                    icon = Icons.Default.QrCodeScanner,
                                    title = "Ready to Scan",
                                    subtitle = "Use live CameraX scanning or pick an image containing a QR code."
                                )
                            }
                        } else Unit
                    }
                    2 -> {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                NeonButton(
                                    text = if (currentPdfFile == null) "Open PDF Document" else "Choose Another PDF",
                                    icon = Icons.Default.PictureAsPdf,
                                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("pdf_open_button")
                                )
                            }
                        }
                        pdfError?.let { err ->
                            item {
                                GlassCard(borderColor = StatusError, modifier = Modifier.fillMaxWidth()) {
                                    Text(err, color = StatusError)
                                }
                            }
                        }
                        pdfPageBitmap?.let { pageBmp ->
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(
                                            onClick = { if (pdfPageIndex > 0) pdfPageIndex-- },
                                            enabled = pdfPageIndex > 0
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous page", tint = NeonCyan)
                                        }
                                        Text(
                                            text = "Page ${pdfPageIndex + 1} of $pdfPageCount",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        IconButton(
                                            onClick = { if (pdfPageIndex < pdfPageCount - 1) pdfPageIndex++ },
                                            enabled = pdfPageIndex < pdfPageCount - 1
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next page", tint = NeonCyan)
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Image(
                                        bitmap = pageBmp.asImageBitmap(),
                                        contentDescription = "PDF page ${pdfPageIndex + 1}",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White)
                                    )
                                }
                            }
                        } ?: item {
                            CyberEmptyState(
                                icon = Icons.Default.PictureAsPdf,
                                title = "Built-in PDF Viewer",
                                subtitle = "Open any PDF document from your device or convert images using Image Tools."
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FileToolsScreen(
    onBack: () -> Unit,
    onOpenPdf: (File) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var files by remember { mutableStateOf<List<ManagedFileItem>>(emptyList()) }

    fun reload() {
        scope.launch {
            files = ImageAndFileTools.listManagedFiles(context)
        }
    }

    LaunchedEffect(Unit) { reload() }

    CyberBackground {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            CyberTopBar(title = "File Manager", subtitle = "${files.size} Managed File(s)", onBack = onBack)

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (files.isEmpty()) {
                    item {
                        CyberEmptyState(
                            icon = Icons.Default.FolderOpen,
                            title = "No exported or downloaded files yet",
                            subtitle = "Files created with Image Tools, Sticker Maker, QR Studio, or Download Manager appear here."
                        )
                    }
                } else {
                    items(files, key = { it.file.absolutePath }) { item ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CyberBadge(text = item.folder, color = ElectricPurple)
                                        CyberBadge(text = ImageAndFileTools.formatFileSize(item.sizeBytes), color = NeonCyan)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(formatShortTime(item.lastModified), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                if (item.mimeType == "application/pdf") {
                                    IconButton(onClick = { onOpenPdf(item.file) }) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = "View PDF", tint = NeonCyan)
                                    }
                                } else {
                                    IconButton(onClick = { ImageAndFileTools.openFileWithSystem(context, item.file, item.mimeType) }) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = "Open file", tint = NeonCyan)
                                    }
                                }
                                IconButton(onClick = { ImageAndFileTools.shareFile(context, item.file, item.mimeType) }) {
                                    Icon(Icons.Default.Share, contentDescription = "Share file", tint = ElectricPurple)
                                }
                                IconButton(onClick = {
                                    item.file.delete()
                                    reload()
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete file", tint = StatusError)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
