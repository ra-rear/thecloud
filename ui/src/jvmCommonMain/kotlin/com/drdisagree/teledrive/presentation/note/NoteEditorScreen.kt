package com.drdisagree.teledrive.presentation.note

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.StrikethroughS
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.drdisagree.teledrive.resources.Res
import com.drdisagree.teledrive.resources.common_back
import com.drdisagree.teledrive.resources.common_save
import com.drdisagree.teledrive.resources.note_body_hint
import com.drdisagree.teledrive.resources.note_bold
import com.drdisagree.teledrive.resources.note_bullet
import com.drdisagree.teledrive.resources.note_code
import com.drdisagree.teledrive.resources.note_discard_action
import com.drdisagree.teledrive.resources.note_discard_message
import com.drdisagree.teledrive.resources.note_discard_title
import com.drdisagree.teledrive.resources.note_edit
import com.drdisagree.teledrive.resources.note_heading
import com.drdisagree.teledrive.resources.note_italic
import com.drdisagree.teledrive.resources.note_link
import com.drdisagree.teledrive.resources.note_link_text
import com.drdisagree.teledrive.resources.note_link_url
import com.drdisagree.teledrive.resources.note_new
import com.drdisagree.teledrive.resources.note_quote
import com.drdisagree.teledrive.resources.note_redo
import com.drdisagree.teledrive.resources.note_save
import com.drdisagree.teledrive.resources.note_save_confirm_message
import com.drdisagree.teledrive.resources.note_save_confirm_title
import com.drdisagree.teledrive.resources.note_strikethrough
import com.drdisagree.teledrive.resources.note_timestamp
import com.drdisagree.teledrive.resources.note_undo
import com.drdisagree.teledrive.resources.note_title_hint
import com.drdisagree.teledrive.presentation.common.AppBackHandler
import com.drdisagree.teledrive.presentation.common.CollectSnackbarMessages
import com.drdisagree.teledrive.presentation.components.BottomBarSnackbarHost
import com.drdisagree.teledrive.presentation.components.ConfirmDialog
import com.drdisagree.teledrive.presentation.components.HorizontalScrollbar
import com.drdisagree.teledrive.presentation.components.LoadingState
import com.drdisagree.teledrive.presentation.components.ProvideColorOsStretchOverscroll
import com.drdisagree.teledrive.presentation.components.colorOsSpringPress
import com.drdisagree.teledrive.presentation.components.glass.GlassScaffold
import com.drdisagree.teledrive.presentation.components.glass.GlassStyles
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarItem
import com.drdisagree.teledrive.presentation.components.glass.GlassToolbarTitle
import com.drdisagree.teledrive.presentation.components.glass.LocalGlassMenuBackdrop
import com.drdisagree.teledrive.presentation.components.glass.LocalLiquidGlass
import com.drdisagree.teledrive.presentation.components.glass.liquidGlass
import com.drdisagree.teledrive.presentation.theme.LocalOverscrollStretch
import com.drdisagree.teledrive.presentation.components.glassAwareTopAppBarColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    onBack: () -> Unit,
    viewModel: NoteEditorViewModel = koinViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var body by remember(state.loading) { mutableStateOf(TextFieldValue(state.body)) }
    val timestampStyle = SpanStyle(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 12.sp
    )
    val bodyTransformation = remember(timestampStyle) { TimestampVisualTransformation(timestampStyle) }

    val initialTitle = remember(state.loading) { state.title }
    val initialBody = remember(state.loading) { state.body }
    val undoStack = remember { mutableStateListOf<TextFieldValue>() }
    val redoStack = remember { mutableStateListOf<TextFieldValue>() }
    val hasChanges = body.text != initialBody || state.title != initialTitle
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }

    fun pushUndo(value: TextFieldValue) {
        if (undoStack.lastOrNull()?.text != value.text) {
            undoStack.add(value)
            if (undoStack.size > UNDO_LIMIT) undoStack.removeAt(0)
        }
        redoStack.clear()
    }

    val undo: () -> Unit = {
        undoStack.removeLastOrNull()?.let { previous ->
            redoStack.add(body)
            body = previous
            viewModel.setBody(previous.text)
        }
    }
    val redo: () -> Unit = {
        redoStack.removeLastOrNull()?.let { next ->
            undoStack.add(body)
            body = next
            viewModel.setBody(next.text)
        }
    }
    val requestBack: () -> Unit = {
        if (hasChanges) showDiscardDialog = true else onBack()
    }
    AppBackHandler { requestBack() }

    if (showDiscardDialog) {
        ConfirmDialog(
            title = stringResource(Res.string.note_discard_title),
            message = stringResource(Res.string.note_discard_message),
            confirmLabel = stringResource(Res.string.note_discard_action),
            destructive = true,
            onConfirm = {
                showDiscardDialog = false
                onBack()
            },
            onDismiss = { showDiscardDialog = false }
        )
    }
    if (showSaveDialog) {
        ConfirmDialog(
            title = stringResource(Res.string.note_save_confirm_title),
            message = stringResource(Res.string.note_save_confirm_message),
            confirmLabel = stringResource(Res.string.common_save),
            onConfirm = {
                showSaveDialog = false
                viewModel.save()
            },
            onDismiss = { showSaveDialog = false }
        )
    }

    val linkText = stringResource(Res.string.note_link_text)
    val linkUrl = stringResource(Res.string.note_link_url)

    CollectSnackbarMessages(viewModel.messages, snackbarHostState)
    LaunchedEffect(Unit) { viewModel.saved.collect { onBack() } }

    ProvideColorOsStretchOverscroll(enabled = LocalOverscrollStretch.current) {
        GlassScaffold(
        modifier = Modifier.imePadding(),
        snackbarHost = { BottomBarSnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = glassAwareTopAppBarColors(),
                title = {
                    GlassToolbarTitle {
                        Text(
                            stringResource(
                                if (state.isNew) Res.string.note_new else Res.string.note_edit
                            )
                        )
                    }
                },
                navigationIcon = {
                    GlassToolbarItem {
                        IconButton(
                            onClick = requestBack,
                            modifier = Modifier.colorOsSpringPress(0.90f)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(Res.string.common_back)
                            )
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!state.loading) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ToolbarButton(
                            Icons.AutoMirrored.Filled.Undo,
                            Res.string.note_undo,
                            undoStack.isNotEmpty(),
                            undo
                        )
                        ToolbarButton(
                            Icons.AutoMirrored.Filled.Redo,
                            Res.string.note_redo,
                            redoStack.isNotEmpty(),
                            redo
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        val canSave = body.text.isNotBlank() && !state.saving
                        val liquidGlass = LocalLiquidGlass.current
                        val backdrop = LocalGlassMenuBackdrop.current
                        val glassFab = liquidGlass && backdrop != null
                        FloatingActionButton(
                            onClick = {
                                if (canSave) {
                                    if (hasChanges) showSaveDialog = true else viewModel.save()
                                }
                            },
                            modifier = Modifier
                                .colorOsSpringPress(0.94f)
                                .then(
                                    if (liquidGlass && backdrop != null) {
                                        Modifier.liquidGlass(backdrop, GlassStyles.toolbarButton())
                                    } else {
                                        Modifier
                                    }
                                ),
                            containerColor = when {
                                glassFab -> Color.Transparent
                                canSave -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest
                            },
                            contentColor = when {
                                glassFab && canSave -> MaterialTheme.colorScheme.primary
                                canSave -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = DISABLED_ALPHA)
                            }
                        ) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = stringResource(Res.string.note_save)
                            )
                        }
                    }
                    MarkdownToolbar(
                        enabled = !state.saving,
                        onAction = { action ->
                            pushUndo(body)
                            body = body.apply(action, linkText, linkUrl)
                            viewModel.setBody(body.text)
                        }
                    )
                }
            }
        }
    ) { padding ->
        if (state.loading) {
            LoadingState(modifier = Modifier.padding(padding))
            return@GlassScaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TextField(
                value = state.title,
                onValueChange = viewModel::setTitle,
                placeholder = {
                    Text(
                        text = stringResource(Res.string.note_title_hint),
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                textStyle = MaterialTheme.typography.headlineSmall,
                singleLine = true,
                enabled = !state.saving,
                colors = borderlessColors(),
                modifier = Modifier.fillMaxWidth()
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            TextField(
                value = body,
                onValueChange = {
                    if (it.text != body.text) pushUndo(body)
                    body = it
                    viewModel.setBody(it.text)
                },
                placeholder = { Text(stringResource(Res.string.note_body_hint)) },
                enabled = !state.saving,
                colors = borderlessColors(),
                visualTransformation = bodyTransformation,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }
        }
    }
}

@Composable
private fun MarkdownToolbar(
    enabled: Boolean,
    onAction: (MarkdownAction) -> Unit
) {
    val liquidGlass = LocalLiquidGlass.current
    val backdrop = LocalGlassMenuBackdrop.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .let { base ->
                if (liquidGlass && backdrop != null) {
                    base.liquidGlass(
                        backdrop,
                        GlassStyles.bar(null, MaterialTheme.colorScheme.surfaceContainerHigh)
                    )
                } else {
                    base.background(MaterialTheme.colorScheme.surfaceContainer)
                }
            }
    ) {
        val toolbarScroll = rememberScrollState()
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .horizontalScroll(toolbarScroll)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            ToolbarButton(Icons.Filled.FormatBold, Res.string.note_bold, enabled) {
                onAction(MarkdownAction.Wrap("**"))
            }
            ToolbarButton(Icons.Filled.FormatItalic, Res.string.note_italic, enabled) {
                onAction(MarkdownAction.Wrap("_"))
            }
            ToolbarButton(Icons.Filled.StrikethroughS, Res.string.note_strikethrough, enabled) {
                onAction(MarkdownAction.Wrap("~~"))
            }
            ToolbarButton(Icons.Filled.Code, Res.string.note_code, enabled) {
                onAction(MarkdownAction.Wrap("`"))
            }
            ToolbarButton(Icons.Filled.Link, Res.string.note_link, enabled) {
                onAction(MarkdownAction.Link)
            }
            ToolbarButton(Icons.Filled.Title, Res.string.note_heading, enabled) {
                onAction(MarkdownAction.LinePrefix("## "))
            }
            ToolbarButton(
                Icons.AutoMirrored.Filled.FormatListBulleted,
                Res.string.note_bullet,
                enabled
            ) {
                onAction(MarkdownAction.LinePrefix("- "))
            }
            ToolbarButton(Icons.Filled.FormatQuote, Res.string.note_quote, enabled) {
                onAction(MarkdownAction.LinePrefix("> "))
            }
            ToolbarButton(Icons.Outlined.Schedule, Res.string.note_timestamp, enabled) {
                onAction(MarkdownAction.Timestamp)
            }
        }
        HorizontalScrollbar(toolbarScroll)
    }
}

@Composable
private fun ToolbarButton(
    icon: ImageVector,
    labelRes: StringResource,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val liquidGlass = LocalLiquidGlass.current
    val backdrop = LocalGlassMenuBackdrop.current
    val glass = liquidGlass && backdrop != null
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        colors = if (glass) {
            IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent
            )
        } else {
            IconButtonDefaults.filledTonalIconButtonColors()
        },
        modifier = Modifier
            .colorOsSpringPress(0.94f)
            .then(
                if (glass) Modifier.liquidGlass(backdrop, GlassStyles.toolbarButton())
                else Modifier
            )
    ) {
        Icon(icon, contentDescription = stringResource(labelRes))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun borderlessColors() = TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    disabledContainerColor = Color.Transparent,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent,
    disabledIndicatorColor = Color.Transparent
)

private val TimestampPattern = Regex("\\[🕒[^\\]]*\\]")

/** Shows inserted timestamps smaller and muted without changing the note text itself. */
private class TimestampVisualTransformation(
    private val style: SpanStyle
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val styled = buildAnnotatedString {
            append(text)
            TimestampPattern.findAll(text.text).forEach { match ->
                addStyle(style, match.range.first, match.range.last + 1)
            }
        }
        return TransformedText(styled, OffsetMapping.Identity)
    }
}

private const val DISABLED_ALPHA = 0.38f
private const val UNDO_LIMIT = 100
