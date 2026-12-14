package com.reiux.lumen.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.reiux.lumen.data.network.GooglePhotosWebItem
import com.reiux.lumen.ui.GPhotosEditSaveTarget
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Edit sections, mirroring the Google Photos web editor. */
enum class GPhotosEditorTab(val label: String, val icon: ImageVector) {
    SUGGESTIONS("Suggestion", Icons.Rounded.AutoAwesome),
    CROP("Crop", Icons.Rounded.Crop),
    TOOLS("Tools", Icons.Rounded.Build),
    ADJUST("Adjust", Icons.Rounded.Tune),
    FILTERS("Filters", Icons.Rounded.FilterVintage),
    MARKUP("Markup", Icons.Rounded.Brush)
}

private data class FilterPreset(val label: String, val values: FloatArray?)

private data class SuggestionPreset(
    val label: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val warmth: Float
)

private data class MarkupStroke(
    val points: List<Offset>,
    val color: Color,
    val widthFraction: Float
)

private val SUGGESTION_PRESETS = listOf(
    SuggestionPreset("Enhance", 0.04f, 0.16f, 0.20f, 0f),
    SuggestionPreset("Warm", 0f, 0.02f, 0.06f, 0.18f),
    SuggestionPreset("Cool", 0f, 0.02f, 0.06f, -0.18f),
    SuggestionPreset("Black & white", 0f, 0.06f, -1f, 0f),
    SuggestionPreset("Vivid", 0f, 0.10f, 0.30f, 0f)
)

private val MARKUP_COLORS = listOf(
    Color.White,
    Color(0xFFFF4D6D),
    Color(0xFFFFC531),
    Color(0xFF3DDC84),
    Color(0xFF4D9EFF),
    Color.Black
)

private val FILTER_PRESETS: List<FilterPreset> = listOf(
    FilterPreset("None", null),
    FilterPreset("Vivid", matrixOf { setSaturation(1.35f); postConcat(contrastMatrix(1.10f)) }),
    FilterPreset("Warm", matrixOf { postConcat(warmthMatrix(0.14f)); postConcat(saturationMatrix(1.08f)) }),
    FilterPreset("Cool", matrixOf { postConcat(warmthMatrix(-0.14f)); postConcat(saturationMatrix(1.05f)) }),
    FilterPreset("Mono", matrixOf { setSaturation(0f); postConcat(contrastMatrix(1.06f)) }),
    FilterPreset("Fade", matrixOf { setSaturation(0.80f); postConcat(contrastMatrix(0.86f)); postConcat(brightnessMatrix(0.06f)) }),
    FilterPreset("Sepia", matrixOf {
        postConcat(
            AndroidColorMatrix(
                floatArrayOf(
                    0.393f, 0.769f, 0.189f, 0f, 0f,
                    0.349f, 0.686f, 0.168f, 0f, 0f,
                    0.272f, 0.534f, 0.131f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }),
    FilterPreset("Film", matrixOf { setSaturation(0.85f); postConcat(warmthMatrix(0.05f)); postConcat(contrastMatrix(1.12f)) })
)

private fun matrixOf(block: AndroidColorMatrix.() -> Unit): FloatArray {
    val matrix = AndroidColorMatrix()
    matrix.block()
    return matrix.array
}

private fun saturationMatrix(saturation: Float): AndroidColorMatrix =
    AndroidColorMatrix().apply { setSaturation(saturation) }

private fun contrastMatrix(contrast: Float): AndroidColorMatrix {
    val translate = (1f - contrast) * 127.5f
    return AndroidColorMatrix(
        floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

private fun brightnessMatrix(brightness: Float): AndroidColorMatrix {
    val translate = brightness * 255f
    return AndroidColorMatrix(
        floatArrayOf(
            1f, 0f, 0f, 0f, translate,
            0f, 1f, 0f, 0f, translate,
            0f, 0f, 1f, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

private fun warmthMatrix(warmth: Float): AndroidColorMatrix =
    AndroidColorMatrix(
        floatArrayOf(
            1f + warmth, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f - warmth, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )

private fun combinedColorValues(
    brightness: Float,
    contrast: Float,
    saturation: Float,
    warmth: Float,
    filterValues: FloatArray?
): FloatArray {
    val matrix = AndroidColorMatrix()
    if (brightness != 0f) matrix.postConcat(brightnessMatrix(brightness))
    if (contrast != 0f) matrix.postConcat(contrastMatrix(1f + contrast))
    if (saturation != 0f) matrix.postConcat(saturationMatrix(1f + saturation))
    if (warmth != 0f) matrix.postConcat(warmthMatrix(warmth))
    if (filterValues != null) matrix.postConcat(AndroidColorMatrix(filterValues))
    return matrix.array
}

/**
 * Native photo editor for G-photos items, styled like the rest of the app.
 *
 * The photo itself is downloaded from Google Photos through the existing web session. Every
 * edit (crop, rotate, filters, adjustments, markup) is non-destructive until Save, and saving
 * hands the rendered image to [onSaveEditedPhoto] with the destination picked by the user. The
 * G-photos (Lumen) and TeleDrive upload pipelines are not modified here.
 */
@Composable
fun GPhotosEditDialog(
    item: GooglePhotosWebItem,
    loadBitmap: suspend () -> Bitmap?,
    onSaveEditedPhoto: (File, GPhotosEditSaveTarget) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var original by remember(item.mediaKey) { mutableStateOf<Bitmap?>(null) }
    var working by remember(item.mediaKey) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(item.mediaKey) { mutableStateOf(true) }
    var loadError by remember(item.mediaKey) { mutableStateOf<String?>(null) }

    var tab by remember { mutableStateOf(GPhotosEditorTab.SUGGESTIONS) }
    var rotation by remember { mutableIntStateOf(0) }
    var flipH by remember { mutableStateOf(false) }
    var flipV by remember { mutableStateOf(false) }
    var cropAspect by remember { mutableStateOf<Float?>(null) }

    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(0f) }
    var warmth by remember { mutableFloatStateOf(0f) }
    var vignette by remember { mutableFloatStateOf(0f) }
    var filterIndex by remember { mutableIntStateOf(0) }

    val strokes = remember { mutableStateListOf<MarkupStroke>() }
    var brushColor by remember { mutableStateOf(Color.White) }
    var brushWidth by remember { mutableFloatStateOf(0.02f) }

    var showSaveSheet by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }

    LaunchedEffect(item.mediaKey) {
        loading = true
        val bitmap = runCatching { loadBitmap() }.getOrNull()
        original = bitmap
        working = bitmap
        loadError = if (bitmap == null) "Couldn't load this photo from Google Photos." else null
        loading = false
    }

    LaunchedEffect(original, rotation, flipH, flipV, cropAspect) {
        val source = original ?: return@LaunchedEffect
        val next = withContext(Dispatchers.Default) {
            deriveWorkingBitmap(source, rotation, flipH, flipV, cropAspect)
        }
        working = next
        strokes.clear()
    }

    val filterValues = FILTER_PRESETS.getOrNull(filterIndex)?.values
    val colorValues = remember(brightness, contrast, saturation, warmth, filterValues) {
        combinedColorValues(brightness, contrast, saturation, warmth, filterValues)
    }
    val colorFilter = remember(colorValues) {
        ColorFilter.colorMatrix(ColorMatrix(colorValues))
    }

    fun resetAll() {
        rotation = 0
        flipH = false
        flipV = false
        cropAspect = null
        brightness = 0f
        contrast = 0f
        saturation = 0f
        warmth = 0f
        vignette = 0f
        filterIndex = 0
        strokes.clear()
    }

    fun saveAs(target: GPhotosEditSaveTarget) {
        val base = working ?: return
        val values = colorValues
        val vignetteStrength = vignette
        val markup = strokes.toList()
        showSaveSheet = false
        saving = true
        scope.launch {
            val file = withContext(Dispatchers.Default) {
                val rendered = renderFinalBitmap(base, values, vignetteStrength, markup)
                withContext(Dispatchers.IO) {
                    val dir = File(context.cacheDir, "gphotos_edits").apply { mkdirs() }
                    val out = File(dir, "edited_${item.mediaKey.takeLast(10)}_${System.currentTimeMillis()}.jpg")
                    out.outputStream().use { stream ->
                        rendered.compress(Bitmap.CompressFormat.JPEG, 95, stream)
                    }
                    rendered.recycle()
                    out
                }
            }
            saving = false
            onSaveEditedPhoto(file, target)
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GlassChromeButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Edit photo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Text(
                            text = "Crop, adjust, filter or mark up your photo",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    GlassChromeButton(onClick = ::resetAll) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset edits", tint = Color.White, modifier = Modifier.size(21.dp))
                    }
                    Button(
                        onClick = { showSaveSheet = true },
                        shape = CircleShape
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save")
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = working
                    when {
                        loading -> CircularProgressIndicator(color = Color.White)
                        bitmap != null -> MarkupPreview(
                            bitmap = bitmap,
                            colorFilter = colorFilter,
                            vignette = vignette,
                            strokes = strokes,
                            markupEnabled = tab == GPhotosEditorTab.MARKUP,
                            onStrokeStart = { point ->
                                strokes.add(MarkupStroke(listOf(point), brushColor, brushWidth))
                            },
                            onStrokePoint = { point ->
                                val index = strokes.lastIndex
                                if (index >= 0) {
                                    val last = strokes[index]
                                    strokes[index] = last.copy(points = last.points + point)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> Text(
                            text = loadError ?: "Nothing to edit",
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(top = 10.dp, bottom = 10.dp)
                    ) {
                        LazyRow(
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(GPhotosEditorTab.entries) { entry ->
                                FilterChip(
                                    selected = tab == entry,
                                    onClick = { tab = entry },
                                    label = { Text(entry.label) },
                                    leadingIcon = {
                                        Icon(entry.icon, contentDescription = null, modifier = Modifier.size(17.dp))
                                    }
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 96.dp, max = 264.dp)
                                .padding(top = 6.dp)
                        ) {
                            when (tab) {
                                GPhotosEditorTab.SUGGESTIONS -> LazyRow(
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(SUGGESTION_PRESETS) { preset ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                brightness = preset.brightness
                                                contrast = preset.contrast
                                                saturation = preset.saturation
                                                warmth = preset.warmth
                                                filterIndex = 0
                                            },
                                            label = { Text(preset.label) }
                                        )
                                    }
                                }

                                GPhotosEditorTab.CROP -> LazyRow(
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val aspects = listOf<Pair<String, Float?>>(
                                        "Original" to null,
                                        "1:1" to 1f,
                                        "4:3" to 4f / 3f,
                                        "3:2" to 3f / 2f,
                                        "16:9" to 16f / 9f,
                                        "9:16" to 9f / 16f
                                    )
                                    items(aspects) { (label, aspect) ->
                                        FilterChip(
                                            selected = cropAspect == aspect,
                                            onClick = { cropAspect = aspect },
                                            label = { Text(label) }
                                        )
                                    }
                                }

                                GPhotosEditorTab.TOOLS -> Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    EditorToolButton(Icons.AutoMirrored.Rounded.RotateLeft, "Rotate left") {
                                        rotation = (rotation + 270) % 360
                                    }
                                    EditorToolButton(Icons.AutoMirrored.Rounded.RotateRight, "Rotate right") {
                                        rotation = (rotation + 90) % 360
                                    }
                                    EditorToolButton(Icons.Rounded.Flip, "Flip") {
                                        flipH = !flipH
                                    }
                                    EditorToolButton(Icons.Rounded.Crop, "Flip vertical") {
                                        flipV = !flipV
                                    }
                                    EditorToolButton(Icons.Rounded.AutoAwesome, "Enhance") {
                                        brightness = 0.04f
                                        contrast = 0.16f
                                        saturation = 0.20f
                                    }
                                }

                                GPhotosEditorTab.ADJUST -> Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 264.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    AdjustmentSlider("Brightness", brightness, -0.5f, 0.5f) { brightness = it }
                                    AdjustmentSlider("Contrast", contrast, -0.5f, 0.5f) { contrast = it }
                                    AdjustmentSlider("Saturation", saturation, -1f, 1f) { saturation = it }
                                    AdjustmentSlider("Warmth", warmth, -0.5f, 0.5f) { warmth = it }
                                    AdjustmentSlider("Vignette", vignette, 0f, 1f) { vignette = it }
                                }

                                GPhotosEditorTab.FILTERS -> LazyRow(
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(FILTER_PRESETS.withIndex().toList()) { (index, preset) ->
                                        FilterChip(
                                            selected = filterIndex == index,
                                            onClick = { filterIndex = index },
                                            label = { Text(preset.label) }
                                        )
                                    }
                                }

                                GPhotosEditorTab.MARKUP -> Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        MARKUP_COLORS.forEach { color ->
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .background(color, CircleShape)
                                                    .border(
                                                        width = if (brushColor == color) 2.5.dp else 1.dp,
                                                        color = if (brushColor == color) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.35f),
                                                        shape = CircleShape
                                                    )
                                                    .clickable { brushColor = color }
                                            )
                                        }
                                        Spacer(Modifier.weight(1f))
                                        IconButton(onClick = {
                                            if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
                                        }) {
                                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke")
                                        }
                                        IconButton(onClick = { strokes.clear() }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Clear markup")
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "Size",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.width(64.dp)
                                        )
                                        Slider(
                                            value = brushWidth,
                                            onValueChange = { brushWidth = it },
                                            valueRange = 0.005f..0.06f,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (saving) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color.White)
                }
            }
        }

        if (showSaveSheet) {
            GlassModalBottomSheet(onDismissRequest = { showSaveSheet = false }) {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                    Text(
                        text = "Save edited photo",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Text(
                        text = "Choose where to keep your edits.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    EditSaveOption(
                        icon = Icons.Rounded.CloudUpload,
                        title = "Google Photos",
                        subtitle = "Upload to your Google Photos cloud with G-photos (Lumen)",
                        onClick = { saveAs(GPhotosEditSaveTarget.GOOGLE_PHOTOS) }
                    )
                    EditSaveOption(
                        icon = Icons.Rounded.Download,
                        title = "This device",
                        subtitle = "Save a copy in Pictures/The Cloud",
                        onClick = { saveAs(GPhotosEditSaveTarget.DEVICE) }
                    )
                    EditSaveOption(
                        icon = Icons.Rounded.SyncAlt,
                        title = "Both",
                        subtitle = "Google Photos cloud and this device",
                        onClick = { saveAs(GPhotosEditSaveTarget.BOTH) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassChromeButton(
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.55f),
        contentColor = Color.White,
        border = ColorOsStyle.glassBorder(emphasized = true)
    ) {
        IconButton(onClick = onClick) { content() }
    }
}

@Composable
private fun EditorToolButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun AdjustmentSlider(
    label: String,
    value: Float,
    rangeStart: Float,
    rangeEnd: Float,
    onValueChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(84.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = rangeStart..rangeEnd,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = ((value - rangeStart) / (rangeEnd - rangeStart) * 100).roundToInt().toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(32.dp)
        )
    }
}

@Composable
private fun EditSaveOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MarkupPreview(
    bitmap: Bitmap,
    colorFilter: ColorFilter,
    vignette: Float,
    strokes: List<MarkupStroke>,
    markupEnabled: Boolean,
    onStrokeStart: (Offset) -> Unit,
    onStrokePoint: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val imageBitmap: ImageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val currentStart by rememberUpdatedState(onStrokeStart)
    val currentPoint by rememberUpdatedState(onStrokePoint)

    Canvas(
        modifier = modifier.pointerInput(markupEnabled, bitmap) {
            if (!markupEnabled) return@pointerInput
            detectDragGestures(
                onDragStart = { offset ->
                    val rect = fitRect(Size(size.width.toFloat(), size.height.toFloat()), bitmap)
                    currentStart(normalize(offset, rect))
                },
                onDrag = { change, _ ->
                    change.consume()
                    val rect = fitRect(Size(size.width.toFloat(), size.height.toFloat()), bitmap)
                    currentPoint(normalize(change.position, rect))
                }
            )
        }
    ) {
        val rect = fitRect(size, bitmap)
        drawImage(
            image = imageBitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(bitmap.width, bitmap.height),
            dstOffset = IntOffset(rect.left.roundToInt(), rect.top.roundToInt()),
            dstSize = IntSize(rect.width.roundToInt(), rect.height.roundToInt()),
            colorFilter = colorFilter
        )
        if (vignette > 0f) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = vignette * 0.85f)),
                    center = rect.center,
                    radius = max(rect.width, rect.height) * 0.62f
                ),
                topLeft = rect.topLeft,
                size = rect.size
            )
        }
        strokes.forEach { stroke ->
            drawMarkupStroke(stroke, rect)
        }
    }
}

private fun DrawScope.drawMarkupStroke(stroke: MarkupStroke, rect: Rect) {
    if (stroke.points.isEmpty()) return
    val strokeWidth = stroke.widthFraction * rect.width
    if (stroke.points.size == 1) {
        drawCircle(
            color = stroke.color,
            radius = strokeWidth / 2f,
            center = mapPoint(stroke.points.first(), rect)
        )
        return
    }
    val path = Path()
    stroke.points.forEachIndexed { index, point ->
        val mapped = mapPoint(point, rect)
        if (index == 0) path.moveTo(mapped.x, mapped.y) else path.lineTo(mapped.x, mapped.y)
    }
    drawPath(
        path = path,
        color = stroke.color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun mapPoint(point: Offset, rect: Rect): Offset =
    Offset(rect.left + point.x * rect.width, rect.top + point.y * rect.height)

private fun normalize(offset: Offset, rect: Rect): Offset =
    Offset(
        ((offset.x - rect.left) / rect.width).coerceIn(0f, 1f),
        ((offset.y - rect.top) / rect.height).coerceIn(0f, 1f)
    )

private fun fitRect(canvasSize: Size, bitmap: Bitmap): Rect {
    if (canvasSize.width <= 0f || canvasSize.height <= 0f) return Rect.Zero
    val scale = min(canvasSize.width / bitmap.width, canvasSize.height / bitmap.height)
    val width = bitmap.width * scale
    val height = bitmap.height * scale
    return Rect(
        offset = Offset((canvasSize.width - width) / 2f, (canvasSize.height - height) / 2f),
        size = Size(width, height)
    )
}

/** Applies the destructive (geometry) edits: rotate, flips, then a centered aspect crop. */
private fun deriveWorkingBitmap(
    original: Bitmap,
    rotationDegrees: Int,
    flipH: Boolean,
    flipV: Boolean,
    aspect: Float?
): Bitmap {
    var source = original
    if (rotationDegrees != 0 || flipH || flipV) {
        val matrix = AndroidMatrix().apply {
            if (flipH) postScale(-1f, 1f)
            if (flipV) postScale(1f, -1f)
            if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
        }
        source = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }
    if (aspect != null && source.width > 0 && source.height > 0) {
        val width = source.width
        val height = source.height
        val currentRatio = width.toFloat() / height
        val rawWidth: Int
        val rawHeight: Int
        if (currentRatio > aspect) {
            rawHeight = height
            rawWidth = (height * aspect).roundToInt()
        } else {
            rawWidth = width
            rawHeight = (width / aspect).roundToInt()
        }
        val cropWidth = rawWidth.coerceIn(1, width)
        val cropHeight = rawHeight.coerceIn(1, height)
        val x = ((width - cropWidth) / 2).coerceIn(0, width - cropWidth)
        val y = ((height - cropHeight) / 2).coerceIn(0, height - cropHeight)
        source = Bitmap.createBitmap(source, x, y, cropWidth, cropHeight)
    }
    return source
}

private fun renderFinalBitmap(
    base: Bitmap,
    colorValues: FloatArray,
    vignette: Float,
    strokes: List<MarkupStroke>
): Bitmap {
    val width = base.width
    val height = base.height
    val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(output)
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        colorFilter = android.graphics.ColorMatrixColorFilter(AndroidColorMatrix(colorValues))
    }
    canvas.drawBitmap(base, 0f, 0f, paint)
    if (vignette > 0f) {
        val alpha = (vignette * 0.85f * 255).roundToInt().coerceIn(0, 255)
        val shader = RadialGradient(
            width / 2f,
            height / 2f,
            max(width, height) * 0.62f,
            intArrayOf(android.graphics.Color.TRANSPARENT, android.graphics.Color.argb(alpha, 0, 0, 0)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), AndroidPaint().apply { this.shader = shader })
    }
    strokes.forEach { stroke ->
        if (stroke.points.isEmpty()) return@forEach
        val markupPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            color = stroke.color.toArgb()
            style = AndroidPaint.Style.STROKE
            strokeWidth = stroke.widthFraction * width
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        val path = AndroidPath()
        stroke.points.forEachIndexed { index, point ->
            val x = point.x * width
            val y = point.y * height
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, markupPaint)
    }
    return output
}
