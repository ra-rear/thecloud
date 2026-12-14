package com.reiux.lumen.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix as AndroidColorMatrix
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterVintage
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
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
import com.drdisagree.teledrive.presentation.components.colorOsSpringPress
import com.drdisagree.teledrive.presentation.components.glass.GlassModalBottomSheet
import com.drdisagree.teledrive.presentation.components.glass.LocalLiquidGlass
import com.drdisagree.teledrive.presentation.theme.ColorOsStyle
import com.reiux.lumen.data.network.GooglePhotosWebItem
import com.reiux.lumen.ui.GPhotosEditSaveTarget
import java.io.File
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Edit sections, mirroring the Google Photos web editor. */
enum class GPhotosEditorTab(val label: String, val icon: ImageVector) {
    SUGGESTIONS("AI Editor", Icons.Rounded.AutoAwesome),
    CROP("Crop", Icons.Rounded.Crop),
    TOOLS("Tools", Icons.Rounded.Build),
    ADJUST("Adjust", Icons.Rounded.Tune),
    FILTERS("Style", Icons.Rounded.FilterVintage),
    MARKUP("Markup", Icons.Rounded.Brush)
}

private data class FilterPreset(val label: String, val values: FloatArray?)

private data class AspectOption(val label: String, val ratio: Float?)

private data class MarkupStroke(
    val points: List<Offset>,
    val color: Color,
    val widthFraction: Float
)

/** Snapshot used by undo/redo for the non-destructive edits. */
private data class EditorSnapshot(
    val adjust: AdjustState,
    val filterIndex: Int,
    val blur: Float,
    val colourFocus: Float,
    val strokes: List<MarkupStroke>
)

/**
 * One destination offered by the editor's save sheet. Hosts (G-photos, TeleDrive) decide what
 * happens to the rendered file, so the editor never touches an upload mechanism itself.
 */
data class EditorSaveOption(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val onSelected: (File) -> Unit
)

/** Every adjustment shown by Google Photos, plus the vignette overlay. */
private data class AdjustState(
    val hdr: Float = 0f,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val whitePoint: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val blackPoint: Float = 0f,
    val saturation: Float = 0f,
    val warmth: Float = 0f,
    val tint: Float = 0f,
    val skinTone: Float = 0f,
    val blueTone: Float = 0f,
    val pop: Float = 0f,
    val vignette: Float = 0f
)

private data class SuggestionPreset(
    val label: String,
    val adjust: AdjustState,
    val filterIndex: Int = 0
)

private val SUGGESTION_PRESETS = listOf(
    SuggestionPreset("Enhance", AdjustState(brightness = 0.04f, contrast = 0.16f, saturation = 0.20f)),
    SuggestionPreset("Dynamic", AdjustState(hdr = 0.5f, contrast = 0.10f, saturation = 0.12f)),
    SuggestionPreset("Colour pop", AdjustState(saturation = 0.45f, pop = 0.40f)),
    SuggestionPreset("B&W portrait", AdjustState(saturation = -1f, contrast = 0.08f, skinTone = 0.12f))
)

private val ASPECT_OPTIONS = listOf(
    AspectOption("Original", null),
    AspectOption("1:1", 1f),
    AspectOption("16:9", 16f / 9f),
    AspectOption("9:16", 9f / 16f),
    AspectOption("5:4", 5f / 4f),
    AspectOption("4:5", 4f / 5f),
    AspectOption("4:3", 4f / 3f),
    AspectOption("3:4", 3f / 4f),
    AspectOption("3:2", 3f / 2f),
    AspectOption("2:3", 2f / 3f)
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
    FilterPreset("Vivid", presetMatrix(1.35f, 1.10f, 0f, 0f)),
    FilterPreset("Playa", presetMatrix(1.20f, 1.15f, 0.10f, 0f)),
    FilterPreset("Honey", presetMatrix(1.15f, 1.05f, 0.16f, 0.04f)),
    FilterPreset("Isla", presetMatrix(1.15f, 1.05f, -0.14f, 0f)),
    FilterPreset("Desert", presetMatrix(0.85f, 1.05f, 0.12f, 0.02f)),
    FilterPreset("Clay", presetMatrix(0.90f, 1.12f, 0.08f, -0.02f)),
    FilterPreset("Palma", presetMatrix(1.25f, 1.08f, -0.05f, 0f)),
    FilterPreset("Blush", presetMatrix(1.10f, 0.98f, 0.10f, 0.06f)),
    FilterPreset("Alpaca", presetMatrix(0.75f, 0.95f, 0.06f, 0.05f)),
    FilterPreset("Modena", presetMatrix(0.90f, 0.92f, 0.12f, 0.04f)),
    FilterPreset("Mono", presetMatrix(0f, 1.06f, 0f, 0f)),
    FilterPreset("Fade", presetMatrix(0.80f, 0.86f, 0f, 0.06f)),
    FilterPreset("Cool", presetMatrix(1.05f, 1.02f, -0.14f, 0f)),
    FilterPreset("Sepia", matrixOf { postConcat(sepiaMatrix()) }),
    FilterPreset("Film", presetMatrix(0.85f, 1.12f, 0.05f, 0f))
)

private fun presetMatrix(saturation: Float, contrast: Float, warmth: Float, brightness: Float): FloatArray =
    matrixOf {
        setSaturation(saturation)
        postConcat(contrastMatrix(contrast))
        postConcat(warmthMatrix(warmth))
        if (brightness != 0f) postConcat(brightnessMatrix(brightness))
    }

private fun AdjustState.toColorValues(filterValues: FloatArray?): FloatArray {
    val matrix = AndroidColorMatrix()
    if (hdr != 0f) {
        matrix.postConcat(contrastMatrix(1f + hdr * 0.4f))
        matrix.postConcat(saturationMatrix(1f + hdr * 0.3f))
    }
    if (brightness != 0f) matrix.postConcat(brightnessMatrix(brightness))
    if (contrast != 0f) matrix.postConcat(contrastMatrix(1f + contrast))
    if (whitePoint != 0f) {
        matrix.postConcat(brightnessMatrix(whitePoint * 0.5f))
        matrix.postConcat(contrastMatrix(1f + whitePoint * 0.4f))
    }
    if (highlights != 0f) {
        matrix.postConcat(contrastMatrix(1f + highlights * 0.5f))
        matrix.postConcat(brightnessMatrix(highlights * 0.4f))
    }
    if (shadows != 0f) {
        matrix.postConcat(brightnessMatrix(shadows * 0.5f))
        matrix.postConcat(contrastMatrix(1f - shadows * 0.3f))
    }
    if (blackPoint != 0f) {
        matrix.postConcat(contrastMatrix(1f + blackPoint))
        matrix.postConcat(brightnessMatrix(-blackPoint * 0.2f))
    }
    if (saturation != 0f) matrix.postConcat(saturationMatrix(1f + saturation))
    if (warmth != 0f) matrix.postConcat(warmthMatrix(warmth))
    if (tint != 0f) matrix.postConcat(tintMatrix(tint))
    if (skinTone != 0f) matrix.postConcat(skinToneMatrix(skinTone))
    if (blueTone != 0f) matrix.postConcat(blueToneMatrix(blueTone))
    if (pop != 0f) {
        matrix.postConcat(saturationMatrix(1f + pop * 0.4f))
        matrix.postConcat(contrastMatrix(1f + pop * 0.4f))
    }
    if (filterValues != null) matrix.postConcat(AndroidColorMatrix(filterValues))
    return matrix.array
}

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

private fun tintMatrix(tint: Float): AndroidColorMatrix =
    AndroidColorMatrix(
        floatArrayOf(
            1f + tint * 0.3f, 0f, 0f, 0f, 0f,
            0f, 1f - tint * 0.6f, 0f, 0f, 0f,
            0f, 0f, 1f + tint * 0.3f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )

private fun skinToneMatrix(strength: Float): AndroidColorMatrix =
    AndroidColorMatrix(
        floatArrayOf(
            1f + strength * 0.15f, 0f, 0f, 0f, 0f,
            0f, 1f - strength * 0.05f, 0f, 0f, 0f,
            0f, 0f, 1f - strength * 0.10f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )

private fun blueToneMatrix(strength: Float): AndroidColorMatrix =
    AndroidColorMatrix(
        floatArrayOf(
            1f - strength * 0.10f, 0f, 0f, 0f, 0f,
            0f, 1f - strength * 0.05f, 0f, 0f, 0f,
            0f, 0f, 1f + strength * 0.20f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )

private fun sepiaMatrix(): AndroidColorMatrix =
    AndroidColorMatrix(
        floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )

/**
 * Native photo editor, styled like the ColorOS 17 gallery editor.
 *
 * [loadBitmap] supplies the full-resolution image (G-photos downloads it from Google Photos,
 * TeleDrive reads its local preview copy). Every edit is non-destructive until Save, and saving
 * hands the rendered file to the matching [EditorSaveOption]. Upload mechanisms are never
 * modified here - the host decides what to do with the file.
 */
@Composable
fun GPhotosEditDialog(
    photoKey: String,
    loadBitmap: suspend () -> Bitmap?,
    saveOptions: List<EditorSaveOption>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var original by remember(photoKey) { mutableStateOf<Bitmap?>(null) }
    var working by remember(photoKey) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(photoKey) { mutableStateOf(true) }
    var loadError by remember(photoKey) { mutableStateOf<String?>(null) }

    var tab by remember { mutableStateOf(GPhotosEditorTab.SUGGESTIONS) }
    var rotation by remember { mutableIntStateOf(0) }
    var flipH by remember { mutableStateOf(false) }
    var flipV by remember { mutableStateOf(false) }
    var straighten by remember { mutableFloatStateOf(0f) }
    var cropAspect by remember { mutableStateOf<Float?>(null) }
    var customCropRect by remember { mutableStateOf<Rect?>(null) }

    var adjust by remember { mutableStateOf(AdjustState()) }
    var filterIndex by remember { mutableIntStateOf(0) }
    var blurStrength by remember { mutableFloatStateOf(0f) }
    var colourFocus by remember { mutableFloatStateOf(0f) }

    val strokes = remember { mutableStateListOf<MarkupStroke>() }
    var brushColor by remember { mutableStateOf(Color.White) }
    var brushWidth by remember { mutableFloatStateOf(0.02f) }

    var showSaveSheet by remember { mutableStateOf(false) }
    var showQualitySheet by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var deriving by remember { mutableStateOf(false) }
    var comparing by remember { mutableStateOf(false) }

    var sizeScale by remember { mutableFloatStateOf(1f) }
    var customSize by remember { mutableStateOf(false) }
    var customScale by remember { mutableFloatStateOf(1f) }
    var jpegQuality by remember { mutableIntStateOf(97) }

    val undoStack = remember { mutableStateListOf<EditorSnapshot>() }
    val redoStack = remember { mutableStateListOf<EditorSnapshot>() }
    var continuousKey by remember { mutableStateOf<String?>(null) }

    fun currentSnapshot() = EditorSnapshot(adjust, filterIndex, blurStrength, colourFocus, strokes.toList())

    fun recordChange(key: String? = null) {
        if (key != null && key == continuousKey) return
        continuousKey = key
        undoStack.add(currentSnapshot())
        if (undoStack.size > 25) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun restoreSnapshot(snapshot: EditorSnapshot) {
        adjust = snapshot.adjust
        filterIndex = snapshot.filterIndex
        blurStrength = snapshot.blur
        colourFocus = snapshot.colourFocus
        strokes.clear()
        strokes.addAll(snapshot.strokes)
        continuousKey = null
    }

    fun undo() {
        val snapshot = undoStack.removeLastOrNull() ?: return
        redoStack.add(currentSnapshot())
        restoreSnapshot(snapshot)
    }

    fun redo() {
        val snapshot = redoStack.removeLastOrNull() ?: return
        undoStack.add(currentSnapshot())
        restoreSnapshot(snapshot)
    }

    LaunchedEffect(photoKey) {
        loading = true
        val bitmap = runCatching { loadBitmap() }.getOrNull()
        original = bitmap
        working = bitmap
        loadError = if (bitmap == null) "Couldn't load this photo from Google Photos." else null
        loading = false
    }

    LaunchedEffect(original, rotation, flipH, flipV, cropAspect) {
        val source = original ?: return@LaunchedEffect
        deriving = true
        delay(120)
        val next = runCatching {
            withContext(Dispatchers.Default) {
                deriveWorkingBitmap(source, rotation, flipH, flipV, cropAspect)
            }
        }.getOrNull()
        if (next != null) {
            working = next
            strokes.clear()
        }
        deriving = false
    }

    val filterValues = FILTER_PRESETS.getOrNull(filterIndex)?.values
    val colorValues = remember(adjust, filterValues) { adjust.toColorValues(filterValues) }
    val grayValues = remember(colorValues) {
        AndroidColorMatrix(colorValues).apply { postConcat(saturationMatrix(0f)) }.array
    }
    val colorFilter = remember(colorValues) { ColorFilter.colorMatrix(ColorMatrix(colorValues)) }

    // Scaling a full-resolution bitmap is expensive; keep it off the main thread.
    val thumbImage by produceState<ImageBitmap?>(null, working) {
        val bitmap = working
        value = if (bitmap == null) null else withContext(Dispatchers.Default) {
            val scale = min(1f, 180f / min(bitmap.width, bitmap.height))
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                (bitmap.height * scale).roundToInt().coerceAtLeast(1),
                true
            ).asImageBitmap()
        }
    }

    val blurSource by produceState<Bitmap?>(null, working) {
        val bitmap = working
        value = if (bitmap == null) null else withContext(Dispatchers.Default) {
            val scale = min(1f, 640f / max(bitmap.width, bitmap.height))
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).roundToInt().coerceAtLeast(1),
                (bitmap.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
        }
    }
    var blurredPreview by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(blurSource, blurStrength) {
        val source = blurSource
        if (source == null || blurStrength <= 0f) {
            blurredPreview = null
            return@LaunchedEffect
        }
        delay(120)
        blurredPreview = withContext(Dispatchers.Default) { softBlur(source, blurStrength) }
    }

    fun resetAll() {
        rotation = 0
        flipH = false
        flipV = false
        straighten = 0f
        cropAspect = null
        adjust = AdjustState()
        filterIndex = 0
        blurStrength = 0f
        colourFocus = 0f
        strokes.clear()
    }

    fun applyCustomCrop() {
        val base = working ?: return
        val crop = customCropRect ?: return
        val x = (crop.left * base.width).roundToInt().coerceIn(0, base.width - 1)
        val y = (crop.top * base.height).roundToInt().coerceIn(0, base.height - 1)
        val cropWidth = (crop.width * base.width).roundToInt().coerceIn(1, base.width - x)
        val cropHeight = (crop.height * base.height).roundToInt().coerceIn(1, base.height - y)
        val cropped = Bitmap.createBitmap(base, x, y, cropWidth, cropHeight)
        customCropRect = null
        rotation = 0
        flipH = false
        flipV = false
        straighten = 0f
        cropAspect = null
        original = cropped
        working = cropped
        strokes.clear()
    }

    fun saveTo(option: EditorSaveOption) {
        val base = working ?: return
        val values = colorValues
        val gray = grayValues
        val vignetteStrength = adjust.vignette
        val blur = blurStrength
        val focus = colourFocus
        val markup = strokes.toList()
        val exportScale = if (customSize) customScale else sizeScale
        val exportQuality = jpegQuality
        val straightenAngle = straighten
        showSaveSheet = false
        saving = true
        scope.launch {
            val file = runCatching {
                withContext(Dispatchers.Default) {
                    val baked = if (straightenAngle != 0f) straightenBitmap(base, straightenAngle) else base
                    val rendered = renderFinalBitmap(baked, values, gray, vignetteStrength, blur, focus, markup)
                    if (baked !== base) baked.recycle()
                    withContext(Dispatchers.IO) {
                        val exportBitmap = if (exportScale < 0.999f) {
                            Bitmap.createScaledBitmap(
                                rendered,
                                (rendered.width * exportScale).roundToInt().coerceAtLeast(1),
                                (rendered.height * exportScale).roundToInt().coerceAtLeast(1),
                                true
                            ).also { if (it !== rendered) rendered.recycle() }
                        } else {
                            rendered
                        }
                        val dir = File(context.cacheDir, "gphotos_edits").apply { mkdirs() }
                        val out = File(dir, "edited_${photoKey.takeLast(10)}_${System.currentTimeMillis()}.jpg")
                        out.outputStream().use { stream ->
                            exportBitmap.compress(Bitmap.CompressFormat.JPEG, exportQuality, stream)
                        }
                        exportBitmap.recycle()
                        out
                    }
                }
            }.getOrNull()
            saving = false
            if (file == null) {
                android.widget.Toast.makeText(
                    context,
                    "Couldn't save the edit - the photo is too large for this device.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
                return@launch
            }
            option.onSelected(file)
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
        val liquidGlass = LocalLiquidGlass.current
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // ColorOS-style top bar: Cancel / Quality / Save, using the app accent and theme.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (liquidGlass) {
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = if (liquidGlass) ColorOsStyle.glassBorder(emphasized = true) else null,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .colorOsSpringPress(0.94f)
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    TextButton(
                        onClick = { showQualitySheet = true },
                        modifier = Modifier
                            .align(Alignment.Center)
                            .colorOsSpringPress(0.94f)
                    ) {
                        Text(
                            text = "Quality",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            Icons.Rounded.UnfoldMore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Button(
                        onClick = { showSaveSheet = true },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .colorOsSpringPress(0.94f)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bitmap = working
                    when {
                        loading -> CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        bitmap != null -> EditorPreview(
                            bitmap = bitmap,
                            original = original,
                            comparing = comparing,
                            colorFilter = colorFilter,
                            grayValues = grayValues,
                            vignette = adjust.vignette,
                            straighten = straighten,
                            blurPreview = blurredPreview,
                            blurStrength = blurStrength,
                            colourFocus = colourFocus,
                            strokes = strokes,
                            markupEnabled = tab == GPhotosEditorTab.MARKUP && !comparing,
                            cropRect = customCropRect,
                            onCropRectChange = { customCropRect = it },
                            onStrokeStart = { point ->
                                recordChange()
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (deriving) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .size(18.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = if (liquidGlass) {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (liquidGlass) ColorOsStyle.glassBorder(emphasized = true) else null
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(top = 8.dp, bottom = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 104.dp, max = 296.dp)
                                .padding(bottom = 4.dp)
                        ) {
                            when (tab) {
                                GPhotosEditorTab.SUGGESTIONS -> SuggestionsPanel(
                                    onApply = { preset ->
                                        recordChange()
                                        adjust = preset.adjust
                                        filterIndex = preset.filterIndex
                                    }
                                )
                                GPhotosEditorTab.CROP -> CropPanel(
                                    selectedAspect = cropAspect,
                                    onSelectAspect = { cropAspect = it },
                                    straighten = straighten,
                                    onStraighten = { straighten = it },
                                    rotation = rotation,
                                    flipH = flipH,
                                    flipV = flipV,
                                    customMode = customCropRect != null,
                                    onCustom = {
                                        cropAspect = null
                                        customCropRect = Rect(0.08f, 0.08f, 0.92f, 0.92f)
                                    },
                                    onApplyCustom = ::applyCustomCrop,
                                    onCancelCustom = { customCropRect = null },
                                    onRotateLeft = { rotation = (rotation + 270) % 360 },
                                    onRotateRight = { rotation = (rotation + 90) % 360 },
                                    onFlip = { flipH = !flipH },
                                    onFlipVertical = { flipV = !flipV },
                                    onReset = {
                                        rotation = 0
                                        flipH = false
                                        flipV = false
                                        straighten = 0f
                                        cropAspect = null
                                        customCropRect = null
                                    }
                                )
                                GPhotosEditorTab.TOOLS -> ToolsPanel(
                                    blurStrength = blurStrength,
                                    onBlur = { blurStrength = it },
                                    colourFocus = colourFocus,
                                    onColourFocus = { colourFocus = it },
                                    onRecord = { key -> recordChange(key) },
                                    onFinish = { continuousKey = null },
                                    onEnhance = {
                                        recordChange()
                                        adjust = SUGGESTION_PRESETS.first().adjust
                                        filterIndex = 0
                                    },
                                    onOpenInGooglePhotos = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Intent.ACTION_VIEW,
                                                    Uri.parse("https://photos.google.com/photo/$photoKey")
                                                )
                                            )
                                        }
                                    }
                                )
                                GPhotosEditorTab.ADJUST -> AdjustPanel(
                                    adjust = adjust,
                                    onRecord = { key -> recordChange(key) },
                                    onFinish = { continuousKey = null },
                                    onChange = { adjust = it }
                                )
                                GPhotosEditorTab.FILTERS -> FiltersPanel(
                                    thumb = thumbImage,
                                    selectedIndex = filterIndex,
                                    onSelect = { index ->
                                        recordChange()
                                        filterIndex = index
                                    }
                                )
                                GPhotosEditorTab.MARKUP -> MarkupPanel(
                                    brushColor = brushColor,
                                    onColor = { brushColor = it },
                                    brushWidth = brushWidth,
                                    onWidth = { brushWidth = it },
                                    onUndo = {
                                        recordChange()
                                        if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex)
                                    },
                                    onClear = {
                                        recordChange()
                                        strokes.clear()
                                    }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = ::undo, enabled = undoStack.isNotEmpty()) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = "Undo",
                                    tint = if (undoStack.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                )
                            }
                            IconButton(onClick = ::redo, enabled = redoStack.isNotEmpty()) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Redo,
                                    contentDescription = "Redo",
                                    tint = if (redoStack.isNotEmpty()) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .colorOsSpringPress(0.9f)
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onPress = {
                                                comparing = true
                                                tryAwaitRelease()
                                                comparing = false
                                            }
                                        )
                                    }
                                    .padding(12.dp)
                            ) {
                                Icon(Icons.Rounded.Compare, contentDescription = "Compare with original", tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                GPhotosEditorTab.entries.forEach { entry ->
                                    val selected = tab == entry
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .colorOsSpringPress(0.92f)
                                            .clickable { tab = entry }
                                            .padding(vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = entry.icon,
                                            contentDescription = entry.label,
                                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(23.dp)
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = entry.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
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
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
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
                    saveOptions.forEach { option ->
                        EditSaveOption(option = option) { saveTo(option) }
                    }
                }
            }
        }
        if (showQualitySheet) {
            val effectiveScale = if (customSize) customScale else sizeScale
            val dimensions = working?.let {
                "${(it.width * effectiveScale).roundToInt()} Ã— ${(it.height * effectiveScale).roundToInt()}"
            } ?: ""
            val estimatedKb = working?.let {
                val pixels = (it.width * effectiveScale).toDouble() * (it.height * effectiveScale).toDouble()
                (pixels * (jpegQuality / 100.0) * 0.25 / 1024).toLong()
            } ?: 0L
            GlassModalBottomSheet(onDismissRequest = { showQualitySheet = false }) {
                Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Image size", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = dimensions,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val sizeOptions = listOf(
                            "Small" to 0.25f,
                            "Medium" to 0.5f,
                            "Large" to 0.75f,
                            "Original" to 1f
                        )
                        items(sizeOptions) { (label, scale) ->
                            FilterChip(
                                selected = !customSize && sizeScale == scale,
                                onClick = {
                                    customSize = false
                                    sizeScale = scale
                                },
                                label = { Text(label) }
                            )
                        }
                        item {
                            FilterChip(
                                selected = customSize,
                                onClick = { customSize = true },
                                label = { Text("Custom") }
                            )
                        }
                    }
                    if (customSize) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Slider(
                                value = customScale,
                                onValueChange = { customScale = it },
                                valueRange = 0.1f..1f,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${(customScale * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.width(48.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Image quality",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val qualityOptions = listOf(
                            "Lowest" to 60,
                            "Low" to 70,
                            "Medium" to 80,
                            "High" to 90,
                            "Best" to 97
                        )
                        items(qualityOptions) { (label, quality) ->
                            FilterChip(
                                selected = jpegQuality == quality,
                                onClick = { jpegQuality = quality },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "Estimated file size: " + if (estimatedKb < 1024) {
                            "$estimatedKb KB"
                        } else {
                            String.format(java.util.Locale.US, "%.1f MB", estimatedKb / 1024.0)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                    TextButton(
                        onClick = {
                            resetAll()
                            showQualitySheet = false
                        },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    ) {
                        Text("Reset all edits")
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionsPanel(onApply: (SuggestionPreset) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SUGGESTION_PRESETS.forEach { preset ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .colorOsSpringPress(0.97f)
                    .clickable { onApply(preset) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(preset.label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun CropPanel(
    selectedAspect: Float?,
    onSelectAspect: (Float?) -> Unit,
    straighten: Float,
    onStraighten: (Float) -> Unit,
    rotation: Int,
    flipH: Boolean,
    flipV: Boolean,
    customMode: Boolean,
    onCustom: () -> Unit,
    onApplyCustom: () -> Unit,
    onCancelCustom: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onFlip: () -> Unit,
    onFlipVertical: () -> Unit,
    onReset: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                EditorChip(
                    label = "Custom",
                    selected = customMode,
                    onClick = onCustom
                )
            }
            items(ASPECT_OPTIONS) { option ->
                EditorChip(
                    label = option.label,
                    selected = !customMode && selectedAspect == option.ratio,
                    onClick = { onSelectAspect(option.ratio) }
                )
            }
        }
        if (customMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.colorOsSpringPress(0.94f)
                ) {
                    TextButton(onClick = onApplyCustom) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Apply crop", color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.colorOsSpringPress(0.94f)
                ) {
                    TextButton(onClick = onCancelCustom) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Text(
                    text = "Drag the corners of the frame",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Straighten",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(76.dp)
            )
            Slider(
                value = straighten,
                onValueChange = onStraighten,
                valueRange = -45f..45f,
                colors = editorSliderColors(),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${straighten.roundToInt()}°",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(38.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.colorOsSpringPress(0.94f)
            ) {
                TextButton(onClick = onReset) { Text("Reset", color = MaterialTheme.colorScheme.onSurface) }
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onRotateLeft, modifier = Modifier.colorOsSpringPress(0.9f)) {
                Icon(Icons.AutoMirrored.Rounded.RotateLeft, contentDescription = "Rotate left", tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = onRotateRight, modifier = Modifier.colorOsSpringPress(0.9f)) {
                Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate right", tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = onFlip, modifier = Modifier.colorOsSpringPress(0.9f)) {
                Icon(Icons.Rounded.Flip, contentDescription = "Flip", tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = onFlipVertical, modifier = Modifier.colorOsSpringPress(0.9f)) {
                Icon(Icons.Rounded.UnfoldMore, contentDescription = "Flip vertical", tint = MaterialTheme.colorScheme.onSurface)
            }
            Text(
                text = "${rotation}°",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ToolsPanel(
    blurStrength: Float,
    onBlur: (Float) -> Unit,
    colourFocus: Float,
    onColourFocus: (Float) -> Unit,
    onRecord: (String) -> Unit,
    onFinish: () -> Unit,
    onEnhance: () -> Unit,
    onOpenInGooglePhotos: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Blur", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(90.dp))
            Slider(
                value = blurStrength,
                onValueChange = { onRecord("blur"); onBlur(it) },
                onValueChangeFinished = onFinish,
                valueRange = 0f..1f,
                colors = editorSliderColors(),
                modifier = Modifier.weight(1f)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Colour focus", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(90.dp))
            Slider(
                value = colourFocus,
                onValueChange = { onRecord("focus"); onColourFocus(it) },
                onValueChangeFinished = onFinish,
                valueRange = 0f..1f,
                colors = editorSliderColors(),
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.colorOsSpringPress(0.94f)
            ) {
                TextButton(onClick = onEnhance) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Enhance", color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.colorOsSpringPress(0.94f)
            ) {
                TextButton(onClick = onOpenInGooglePhotos) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Google AI tools", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        Text(
            text = "Google AI tools opens this photo in Google Photos with the same account - Google's AI editing only runs on their own site.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AdjustPanel(
    adjust: AdjustState,
    onRecord: (String) -> Unit,
    onFinish: () -> Unit,
    onChange: (AdjustState) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 296.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        AdjustSlider("HDR effect", adjust.hdr, onRecord, onFinish) { onChange(adjust.copy(hdr = it)) }
        AdjustSlider("Brightness", adjust.brightness, onRecord, onFinish) { onChange(adjust.copy(brightness = it)) }
        AdjustSlider("Contrast", adjust.contrast, onRecord, onFinish) { onChange(adjust.copy(contrast = it)) }
        AdjustSlider("White point", adjust.whitePoint, onRecord, onFinish) { onChange(adjust.copy(whitePoint = it)) }
        AdjustSlider("Highlights", adjust.highlights, onRecord, onFinish) { onChange(adjust.copy(highlights = it)) }
        AdjustSlider("Shadow", adjust.shadows, onRecord, onFinish) { onChange(adjust.copy(shadows = it)) }
        AdjustSlider("Black point", adjust.blackPoint, onRecord, onFinish) { onChange(adjust.copy(blackPoint = it)) }
        AdjustSlider("Saturation", adjust.saturation, onRecord, onFinish) { onChange(adjust.copy(saturation = it)) }
        AdjustSlider("Warmth", adjust.warmth, onRecord, onFinish) { onChange(adjust.copy(warmth = it)) }
        AdjustSlider("Tint", adjust.tint, onRecord, onFinish) { onChange(adjust.copy(tint = it)) }
        AdjustSlider("Skin tone", adjust.skinTone, onRecord, onFinish) { onChange(adjust.copy(skinTone = it)) }
        AdjustSlider("Blue tone", adjust.blueTone, onRecord, onFinish) { onChange(adjust.copy(blueTone = it)) }
        AdjustSlider("Pop", adjust.pop, onRecord, onFinish) { onChange(adjust.copy(pop = it)) }
        AdjustSlider("Vignette", adjust.vignette, onRecord, onFinish, rangeStart = 0f, rangeEnd = 1f) { onChange(adjust.copy(vignette = it)) }
    }
}

@Composable
private fun AdjustSlider(
    label: String,
    value: Float,
    onRecord: (String) -> Unit,
    onFinish: () -> Unit,
    rangeStart: Float = -1f,
    rangeEnd: Float = 1f,
    onValueChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(88.dp)
        )
        Slider(
            value = value,
            onValueChange = { onRecord("adjust:$label"); onValueChange(it) },
            onValueChangeFinished = onFinish,
            valueRange = rangeStart..rangeEnd,
            colors = editorSliderColors(),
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
private fun FiltersPanel(
    thumb: ImageBitmap?,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items(FILTER_PRESETS.withIndex().toList()) { (index, preset) ->
            FilterThumbnail(
                source = thumb,
                filterValues = preset.values,
                label = preset.label,
                selected = index == selectedIndex,
                onClick = { onSelect(index) }
            )
        }
    }
}

@Composable
private fun FilterThumbnail(
    source: ImageBitmap?,
    filterValues: FloatArray?,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .colorOsSpringPress(0.95f)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .requiredSize(72.dp)
                .clip(RoundedCornerShape(12.dp))
                .then(
                    if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                    else Modifier
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val image = source ?: return@Canvas
                val side = min(image.width, image.height)
                val srcX = (image.width - side) / 2
                val srcY = (image.height - side) / 2
                drawImage(
                    image = image,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(side, side),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    colorFilter = filterValues?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun MarkupPanel(
    brushColor: Color,
    onColor: (Color) -> Unit,
    brushWidth: Float,
    onWidth: (Float) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit
) {
    Column(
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
                        .colorOsSpringPress(0.9f)
                        .background(color, CircleShape)
                        .border(
                            width = if (brushColor == color) 2.5.dp else 1.dp,
                            color = if (brushColor == color) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                        .clickable { onColor(color) }
                )
            }
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onUndo, modifier = Modifier.colorOsSpringPress(0.9f)) {
                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke", tint = MaterialTheme.colorScheme.onSurface)
            }
            IconButton(onClick = onClear, modifier = Modifier.colorOsSpringPress(0.9f)) {
                Icon(Icons.Rounded.Delete, contentDescription = "Clear markup", tint = MaterialTheme.colorScheme.onSurface)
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
                onValueChange = onWidth,
                valueRange = 0.005f..0.06f,
                colors = editorSliderColors(),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun EditorChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.colorOsSpringPress(0.94f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun editorSliderColors() = SliderDefaults.colors(
    thumbColor = MaterialTheme.colorScheme.primary,
    activeTrackColor = MaterialTheme.colorScheme.primary,
    inactiveTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f),
    activeTickColor = Color.Transparent,
    inactiveTickColor = Color.Transparent
)

@Composable
private fun EditSaveOption(option: EditorSaveOption, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .colorOsSpringPress(0.97f)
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
                Icon(option.icon, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(option.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                option.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditorPreview(
    bitmap: Bitmap,
    original: Bitmap?,
    comparing: Boolean,
    colorFilter: ColorFilter,
    grayValues: FloatArray,
    vignette: Float,
    straighten: Float,
    blurPreview: Bitmap?,
    blurStrength: Float,
    colourFocus: Float,
    strokes: List<MarkupStroke>,
    markupEnabled: Boolean,
    cropRect: Rect?,
    onCropRectChange: (Rect) -> Unit,
    onStrokeStart: (Offset) -> Unit,
    onStrokePoint: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val imageBitmap: ImageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val originalImage: ImageBitmap? = remember(original) { original?.asImageBitmap() }
    val currentStart by rememberUpdatedState(onStrokeStart)
    val currentPoint by rememberUpdatedState(onStrokePoint)
    val currentCrop by rememberUpdatedState(cropRect)
    val currentCropChange by rememberUpdatedState(onCropRectChange)

    Canvas(
        modifier = modifier.pointerInput(cropRect != null, markupEnabled, bitmap) {
            val imageRect = fitRect(Size(size.width.toFloat(), size.height.toFloat()), bitmap)
            if (cropRect != null) {
                var handle = 0
                val touchSlop = 30.dp.toPx()
                detectDragGestures(
                    onDragStart = { position ->
                        val r = currentCrop ?: return@detectDragGestures
                        val cropPx = Rect(
                            imageRect.left + r.left * imageRect.width,
                            imageRect.top + r.top * imageRect.height,
                            imageRect.left + r.right * imageRect.width,
                            imageRect.top + r.bottom * imageRect.height
                        )
                        handle = when {
                            (position - cropPx.topLeft).getDistance() < touchSlop -> 1
                            (position - cropPx.topRight).getDistance() < touchSlop -> 2
                            (position - cropPx.bottomLeft).getDistance() < touchSlop -> 3
                            (position - cropPx.bottomRight).getDistance() < touchSlop -> 4
                            cropPx.contains(position) -> 5
                            else -> 0
                        }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val r = currentCrop ?: return@detectDragGestures
                        if (handle == 0) return@detectDragGestures
                        val dx = dragAmount.x / imageRect.width
                        val dy = dragAmount.y / imageRect.height
                        val minSize = 0.08f
                        val next = when (handle) {
                            1 -> Rect(
                                (r.left + dx).coerceIn(0f, r.right - minSize),
                                (r.top + dy).coerceIn(0f, r.bottom - minSize),
                                r.right,
                                r.bottom
                            )
                            2 -> Rect(
                                r.left,
                                (r.top + dy).coerceIn(0f, r.bottom - minSize),
                                (r.right + dx).coerceIn(r.left + minSize, 1f),
                                r.bottom
                            )
                            3 -> Rect(
                                (r.left + dx).coerceIn(0f, r.right - minSize),
                                r.top,
                                r.right,
                                (r.bottom + dy).coerceIn(r.top + minSize, 1f)
                            )
                            4 -> Rect(
                                r.left,
                                r.top,
                                (r.right + dx).coerceIn(r.left + minSize, 1f),
                                (r.bottom + dy).coerceIn(r.top + minSize, 1f)
                            )
                            else -> {
                                val width = r.width
                                val height = r.height
                                val left = (r.left + dx).coerceIn(0f, 1f - width)
                                val top = (r.top + dy).coerceIn(0f, 1f - height)
                                Rect(left, top, left + width, top + height)
                            }
                        }
                        currentCropChange(next)
                    }
                )
            } else if (markupEnabled) {
                detectDragGestures(
                    onDragStart = { offset -> currentStart(normalize(offset, imageRect)) },
                    onDrag = { change, _ ->
                        change.consume()
                        currentPoint(normalize(change.position, imageRect))
                    }
                )
            }
        }
    ) {
        if (comparing && originalImage != null) {
            val compareRect = fitRect(size, original ?: bitmap)
            drawImage(
                image = originalImage,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(originalImage.width, originalImage.height),
                dstOffset = IntOffset(compareRect.left.roundToInt(), compareRect.top.roundToInt()),
                dstSize = IntSize(compareRect.width.roundToInt(), compareRect.height.roundToInt())
            )
            return@Canvas
        }
        val rect = fitRect(size, bitmap)
        val srcRect = android.graphics.Rect(0, 0, bitmap.width, bitmap.height)
        val dstRect = RectF(rect.left, rect.top, rect.right, rect.bottom)
        val coverScale = if (straighten != 0f) {
            val angle = Math.toRadians(straighten.toDouble())
            val c = abs(cos(angle)).toFloat()
            val s = abs(sin(angle)).toFloat()
            max(rect.width / (rect.width * c + rect.height * s), rect.height / (rect.width * s + rect.height * c))
        } else {
            1f
        }

        withTransform({
            if (straighten != 0f) {
                rotate(straighten, pivot = rect.center)
                scale(coverScale, coverScale, pivot = rect.center)
            }
        }) {
            drawImage(
                image = imageBitmap,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(bitmap.width, bitmap.height),
                dstOffset = IntOffset(rect.left.roundToInt(), rect.top.roundToInt()),
                dstSize = IntSize(rect.width.roundToInt(), rect.height.roundToInt()),
                colorFilter = colorFilter
            )

            if (colourFocus > 0f) {
                drawIntoCanvas { canvas ->
                    val native = canvas.nativeCanvas
                    val save = native.saveLayer(dstRect, null)
                    native.drawBitmap(
                        bitmap,
                        srcRect,
                        dstRect,
                        AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG).apply {
                            this.colorFilter = android.graphics.ColorMatrixColorFilter(AndroidColorMatrix(grayValues))
                        }
                    )
                    native.drawRect(dstRect, edgeMaskPaint(colourFocus, dstRect))
                    native.restoreToCount(save)
                }
            }

            if (blurPreview != null && blurStrength > 0f) {
                drawImage(
                    image = blurPreview.asImageBitmap(),
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(blurPreview.width, blurPreview.height),
                    dstOffset = IntOffset(rect.left.roundToInt(), rect.top.roundToInt()),
                    dstSize = IntSize(rect.width.roundToInt(), rect.height.roundToInt()),
                    alpha = (blurStrength * 1.5f).coerceIn(0f, 1f),
                    colorFilter = colorFilter
                )
            }
        }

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

        strokes.forEach { stroke -> drawMarkupStroke(stroke, rect) }

        cropRect?.let { crop -> drawCropOverlay(rect, crop) }
    }
}

private fun DrawScope.drawCropOverlay(rect: Rect, crop: Rect) {
    val cropPx = Rect(
        rect.left + crop.left * rect.width,
        rect.top + crop.top * rect.height,
        rect.left + crop.right * rect.width,
        rect.top + crop.bottom * rect.height
    )
    val dim = Color.Black.copy(alpha = 0.55f)
    drawRect(dim, rect.topLeft, Size(rect.width, cropPx.top - rect.top))
    drawRect(dim, Offset(rect.left, cropPx.bottom), Size(rect.width, rect.bottom - cropPx.bottom))
    drawRect(dim, Offset(rect.left, cropPx.top), Size(cropPx.left - rect.left, cropPx.height))
    drawRect(dim, Offset(cropPx.right, cropPx.top), Size(rect.right - cropPx.right, cropPx.height))
    drawRect(Color.White, cropPx.topLeft, cropPx.size, style = Stroke(1.5.dp.toPx()))
    val handleRadius = 5.dp.toPx()
    listOf(cropPx.topLeft, cropPx.topRight, cropPx.bottomLeft, cropPx.bottomRight).forEach { corner ->
        drawCircle(Color.White, radius = handleRadius, center = corner)
    }
}

private fun edgeMaskPaint(strength: Float, rect: RectF): AndroidPaint =
    AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            rect.centerX(),
            rect.centerY(),
            max(rect.width(), rect.height()) * 0.62f,
            intArrayOf(android.graphics.Color.TRANSPARENT, android.graphics.Color.argb((strength * 255).toInt(), 0, 0, 0)),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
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

/** Applies the destructive (geometry) edits: rotate, flips and an aspect crop. */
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

/** Rotates by a small angle and crops the largest centered rect that keeps the original aspect. */
private fun straightenBitmap(source: Bitmap, degrees: Float): Bitmap {
    val width = source.width.toDouble()
    val height = source.height.toDouble()
    val angle = Math.toRadians(degrees.toDouble())
    val cosA = abs(cos(angle))
    val sinA = abs(sin(angle))
    val ratio = width / height
    val halfWidth = min(
        (width / 2.0) / (cosA + sinA / ratio),
        (height / 2.0) / (sinA + cosA / ratio)
    )
    val cropWidth = (halfWidth * 2).roundToInt().coerceIn(1, source.width)
    val cropHeight = (cropWidth / ratio).roundToInt().coerceIn(1, source.height)
    val output = Bitmap.createBitmap(cropWidth, cropHeight, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(output)
    val matrix = AndroidMatrix().apply {
        postTranslate(-source.width / 2f, -source.height / 2f)
        postRotate(degrees)
        postTranslate(cropWidth / 2f, cropHeight / 2f)
    }
    canvas.drawBitmap(source, matrix, AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG))
    return output
}

/** Cheap soft blur: downscale then upscale, which keeps the effect smooth and fast. */
private fun softBlur(source: Bitmap, strength: Float): Bitmap {
    val factor = 1f + strength.coerceIn(0f, 1f) * 9f
    val width = (source.width / factor).roundToInt().coerceIn(1, source.width)
    val height = (source.height / factor).roundToInt().coerceIn(1, source.height)
    val small = Bitmap.createScaledBitmap(source, width, height, true)
    val output = Bitmap.createScaledBitmap(small, source.width, source.height, true)
    if (small !== source && small !== output) small.recycle()
    return output
}

private fun renderFinalBitmap(
    base: Bitmap,
    colorValues: FloatArray,
    grayValues: FloatArray,
    vignette: Float,
    blurStrength: Float,
    colourFocus: Float,
    strokes: List<MarkupStroke>
): Bitmap {
    val width = base.width
    val height = base.height
    val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(output)
    val fullRect = RectF(0f, 0f, width.toFloat(), height.toFloat())
    val srcRect = android.graphics.Rect(0, 0, width, height)

    canvas.drawBitmap(
        base,
        0f,
        0f,
        AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG).apply {
            colorFilter = android.graphics.ColorMatrixColorFilter(AndroidColorMatrix(colorValues))
        }
    )

    if (colourFocus > 0f) {
        val save = canvas.saveLayer(fullRect, null)
        canvas.drawBitmap(
            base,
            0f,
            0f,
            AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG).apply {
                colorFilter = android.graphics.ColorMatrixColorFilter(AndroidColorMatrix(grayValues))
            }
        )
        canvas.drawRect(fullRect, edgeMaskPaint(colourFocus, fullRect))
        canvas.restoreToCount(save)
    }

    if (blurStrength > 0f) {
        val blurred = softBlur(base, blurStrength)
        canvas.drawBitmap(
            blurred,
            0f,
            0f,
            AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG).apply {
                colorFilter = android.graphics.ColorMatrixColorFilter(AndroidColorMatrix(colorValues))
                alpha = ((blurStrength * 1.5f).coerceIn(0f, 1f) * 255).roundToInt()
            }
        )
        if (blurred !== base) blurred.recycle()
    }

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
        val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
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
        canvas.drawPath(path, paint)
    }
    return output
}

/**
 * Writes an edited image to the device gallery (Pictures/The Cloud) without deleting the source.
 * Returns true when the copy was stored.
 */
suspend fun saveEditedImageToDevice(context: Context, file: File): Boolean =
    withContext(Dispatchers.IO) {
        val extension = file.extension.ifBlank { "jpg" }
        val mime = if (extension.equals("png", ignoreCase = true)) "image/png" else "image/jpeg"
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "Edited_${System.currentTimeMillis()}.$extension")
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/The Cloud")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = context.contentResolver.insert(collection, values)
        try {
            if (uri == null) return@withContext false
            context.contentResolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            } ?: return@withContext false
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            true
        } catch (t: Throwable) {
            uri?.let { context.contentResolver.delete(it, null, null) }
            false
        }
    }
