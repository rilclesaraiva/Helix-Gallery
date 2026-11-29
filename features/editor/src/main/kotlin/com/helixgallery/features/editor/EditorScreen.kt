// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.features.editor

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.helixgallery.core.designsystem.component.HelixFloatingActions
import com.helixgallery.core.designsystem.component.HelixFloatingBackButton
import com.helixgallery.core.designsystem.component.HelixFloatingCircle
import com.helixgallery.core.designsystem.component.HelixIcons
import com.helixgallery.core.designsystem.component.HelixLoading
import com.helixgallery.core.designsystem.component.HelixModalSheet
import com.helixgallery.core.designsystem.theme.MarkupPalette

private enum class Tab { Crop, Markup, Adjust, Filters }

/** Editor: girar, espelhar, cortar, marcar (caneta, realce, borrão, pixelado), ajustar e filtros. Salva uma cópia; o original não muda. */
@Composable
fun EditorScreen(
    uri: String,
    displayName: String,
    relativePath: String,
    takenMs: Long,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: EditorViewModel = viewModel()
    val context = LocalContext.current
    val load by viewModel.load.collectAsStateWithLifecycle()
    val params by viewModel.params.collectAsStateWithLifecycle()
    val preview by viewModel.preview.collectAsStateWithLifecycle()
    val saving by viewModel.saving.collectAsStateWithLifecycle()
    val canRedo by viewModel.canRedo.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.Crop) }
    var markKind by rememberSaveable { mutableStateOf(MarkKind.Pen) }
    var colorIndex by rememberSaveable { mutableIntStateOf(2) }
    var markWidth by rememberSaveable(markKind) { mutableFloatStateOf(defaultMarkWidth(markKind)) }
    var textEdit by remember { mutableStateOf<TextEdit?>(null) }
    val markColor = MarkupPalette[colorIndex].let { if (markKind == MarkKind.Highlighter) it.copy(alpha = 0.4f) else it }
    androidx.compose.runtime.LaunchedEffect(uri) { viewModel.open(uri) }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        when (load) {
            EditorLoad.Loading -> HelixLoading()
            EditorLoad.Failed -> Text(
                stringResource(R.string.editor_load_failed),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center).padding(32.dp),
            )
            EditorLoad.Ready -> {
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth().statusBarsPadding().padding(top = 64.dp, bottom = 8.dp)) {
                        preview?.let {
                            EditCanvas(
                                image = it,
                                params = params,
                                cropping = tab == Tab.Crop,
                                onCropChange = { frame -> viewModel.update { p -> p.copy(crop = frame) } },
                                marking = if (tab == Tab.Markup) Marking(markKind, markColor, markWidth) else null,
                                onMark = viewModel::addMark,
                                onTextTap = { point, index ->
                                    val old = index?.let { params.marks.getOrNull(it) as? TextMark }
                                    textEdit = TextEdit(index, old?.text.orEmpty(), point)
                                },
                                onTextMove = { index, x, y ->
                                    (params.marks.getOrNull(index) as? TextMark)?.let { viewModel.replaceMark(index, it.copy(x = x, y = y)) }
                                },
                            )
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.extraLarge,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(Modifier.navigationBarsPadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Tab.entries.forEach { t ->
                                        FilterChip(
                                            selected = tab == t,
                                            onClick = { tab = t },
                                            label = { Text(stringResource(tabLabel(t))) },
                                        )
                                    }
                                }
                                if (!params.isUnchanged) {
                                    TextButton(onClick = viewModel::reset) { Text(stringResource(R.string.editor_reset)) }
                                }
                            }
                            when (tab) {
                                Tab.Crop -> CropControls(params, viewModel::selectAspect, viewModel::rotate, viewModel::flip)
                                Tab.Markup -> MarkupControls(
                                    kind = markKind,
                                    onKind = { markKind = it },
                                    colorIndex = colorIndex,
                                    onColor = { colorIndex = it },
                                    width = markWidth,
                                    onWidth = { markWidth = it },
                                    canUndo = params.marks.isNotEmpty(),
                                    canRedo = canRedo,
                                    onUndo = viewModel::undoMark,
                                    onRedo = viewModel::redoMark,
                                )
                                Tab.Adjust -> AdjustControls(params, viewModel::update)
                                Tab.Filters -> FilterControls(params, viewModel::update)
                            }
                        }
                    }
                }
            }
        }
        textEdit?.let { edit ->
            TextEditSheet(
                initial = edit.text,
                canDelete = edit.index != null,
                onDone = { value ->
                    val index = edit.index
                    if (index == null) {
                        if (value.isNotBlank()) {
                            viewModel.addMark(TextMark(value, markColor.toArgb(), markWidth, edit.at.x, edit.at.y))
                        }
                    } else {
                        val old = params.marks.getOrNull(index) as? TextMark
                        if (old != null) {
                            if (value.isBlank()) viewModel.removeMark(index) else viewModel.replaceMark(index, old.copy(text = value))
                        }
                    }
                },
                onDelete = { edit.index?.let(viewModel::removeMark) },
                onDismiss = { textEdit = null },
            )
        }
        HelixFloatingBackButton(onClick = onClose, modifier = Modifier.align(Alignment.TopStart))
        if (load == EditorLoad.Ready) {
            HelixFloatingActions(Modifier.align(Alignment.TopEnd)) {
                HelixFloatingCircle {
                    IconButton(
                        enabled = !saving && !params.isUnchanged,
                        onClick = {
                            viewModel.save(displayName, relativePath, takenMs) { ok ->
                                Toast.makeText(
                                    context,
                                    if (ok) R.string.editor_saved else R.string.editor_failed,
                                    Toast.LENGTH_LONG,
                                ).show()
                                if (ok) onClose()
                            }
                        },
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.editor_save))
                    }
                }
            }
        }
    }
}

private fun tabLabel(tab: Tab): Int = when (tab) {
    Tab.Crop -> R.string.editor_crop
    Tab.Markup -> R.string.editor_markup
    Tab.Adjust -> R.string.editor_adjust
    Tab.Filters -> R.string.editor_filters
}

private fun aspectLabel(aspect: CropAspect): Int = when (aspect) {
    CropAspect.Free -> R.string.editor_aspect_free
    CropAspect.Square -> R.string.editor_aspect_square
    CropAspect.FourThree -> R.string.editor_aspect_4_3
    CropAspect.ThreeFour -> R.string.editor_aspect_3_4
    CropAspect.SixteenNine -> R.string.editor_aspect_16_9
    CropAspect.NineSixteen -> R.string.editor_aspect_9_16
}

private fun filterLabel(filter: EditFilter): Int = when (filter) {
    EditFilter.None -> R.string.editor_filter_none
    EditFilter.Mono -> R.string.editor_filter_mono
    EditFilter.Sepia -> R.string.editor_filter_sepia
    EditFilter.Vivid -> R.string.editor_filter_vivid
    EditFilter.Cool -> R.string.editor_filter_cool
    EditFilter.Warm -> R.string.editor_filter_warm
    EditFilter.Fade -> R.string.editor_filter_fade
}

@Composable
private fun CropControls(
    params: EditParams,
    onAspect: (CropAspect) -> Unit,
    onRotate: (clockwise: Boolean) -> Unit,
    onFlip: () -> Unit,
) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CropAspect.entries.forEach { aspect ->
            FilterChip(
                selected = params.aspect == aspect,
                onClick = { onAspect(aspect) },
                label = { Text(stringResource(aspectLabel(aspect))) },
            )
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        IconButton(onClick = { onRotate(false) }) {
            Icon(HelixIcons.RotateLeft, contentDescription = stringResource(R.string.editor_rotate_left))
        }
        IconButton(onClick = { onRotate(true) }) {
            Icon(HelixIcons.RotateRight, contentDescription = stringResource(R.string.editor_rotate_right))
        }
        IconButton(onClick = onFlip) {
            Icon(HelixIcons.Flip, contentDescription = stringResource(R.string.editor_flip))
        }
    }
}

private fun kindLabel(kind: MarkKind): Int = when (kind) {
    MarkKind.Pen -> R.string.editor_mark_pen
    MarkKind.Highlighter -> R.string.editor_mark_highlighter
    MarkKind.Blur -> R.string.editor_mark_blur
    MarkKind.Pixelate -> R.string.editor_mark_pixelate
    MarkKind.Text -> R.string.editor_mark_text
}

/** Espessura de partida (fração do lado menor da foto) e o intervalo do controle, por ferramenta. */
private fun defaultMarkWidth(kind: MarkKind): Float = when (kind) {
    MarkKind.Pen -> 0.012f
    MarkKind.Highlighter -> 0.035f
    MarkKind.Blur, MarkKind.Pixelate -> 0.09f
    MarkKind.Text -> 0.06f
}

private fun markWidthRange(kind: MarkKind): ClosedFloatingPointRange<Float> = when (kind) {
    MarkKind.Pen -> 0.004f..0.04f
    MarkKind.Highlighter -> 0.015f..0.08f
    MarkKind.Blur, MarkKind.Pixelate -> 0.03f..0.2f
    MarkKind.Text -> 0.025f..0.15f
}

@Composable
private fun MarkupControls(
    kind: MarkKind,
    onKind: (MarkKind) -> Unit,
    colorIndex: Int,
    onColor: (Int) -> Unit,
    width: Float,
    onWidth: (Float) -> Unit,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MarkKind.entries.forEach { k ->
            FilterChip(
                selected = kind == k,
                onClick = { onKind(k) },
                label = { Text(stringResource(kindLabel(k))) },
            )
        }
    }
    LabeledSlider(stringResource(R.string.editor_mark_size), width, markWidthRange(kind), onWidth)
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (kind == MarkKind.Pen || kind == MarkKind.Highlighter || kind == MarkKind.Text) {
            Row(
                Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MarkupPalette.forEachIndexed { index, color ->
                    val selected = index == colorIndex
                    val colorDescription = stringResource(R.string.editor_mark_color, index + 1)
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(MaterialTheme.shapes.extraLarge)
                            .background(color)
                            .border(
                                if (selected) 3.dp else 1.dp,
                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                MaterialTheme.shapes.extraLarge,
                            )
                            .selectable(selected = selected, role = Role.RadioButton, onClick = { onColor(index) })
                            .semantics { contentDescription = colorDescription },
                    )
                }
            }
        } else {
            Text(
                stringResource(R.string.editor_mark_cover_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
        IconButton(enabled = canUndo, onClick = onUndo) {
            Icon(HelixIcons.Undo, contentDescription = stringResource(R.string.editor_undo))
        }
        IconButton(enabled = canRedo, onClick = onRedo) {
            Icon(HelixIcons.Redo, contentDescription = stringResource(R.string.editor_redo))
        }
    }
}

private data class TextEdit(val index: Int?, val text: String, val at: MarkPoint)

/** Painel para escrever (ou mudar, ou apagar) um texto da foto. */
@Composable
private fun TextEditSheet(
    initial: String,
    canDelete: Boolean,
    onDone: (String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    HelixModalSheet(onDismiss = onDismiss) {
        val sheet = this
        var text by remember { mutableStateOf(initial) }
        val focus = remember { FocusRequester() }
        Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.editor_text_title), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text(stringResource(R.string.editor_text_label)) },
                shape = MaterialTheme.shapes.large,
                minLines = 1,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (canDelete) {
                    TextButton(onClick = {
                        onDelete()
                        sheet.dismiss()
                    }) { Text(stringResource(R.string.editor_text_delete)) }
                }
                Box(Modifier.weight(1f))
                Button(onClick = {
                    onDone(text)
                    sheet.dismiss()
                }) { Text(stringResource(R.string.editor_text_done)) }
            }
        }
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}

@Composable
private fun AdjustControls(params: EditParams, update: ((EditParams) -> EditParams) -> Unit) {
    LabeledSlider(stringResource(R.string.editor_brightness), params.brightness, -0.5f..0.5f) { v -> update { it.copy(brightness = v) } }
    LabeledSlider(stringResource(R.string.editor_contrast), params.contrast, 0.5f..1.5f) { v -> update { it.copy(contrast = v) } }
    LabeledSlider(stringResource(R.string.editor_saturation), params.saturation, 0f..2f) { v -> update { it.copy(saturation = v) } }
}

@Composable
private fun FilterControls(params: EditParams, update: ((EditParams) -> EditParams) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EditFilter.entries.forEach { filter ->
            FilterChip(
                selected = params.filter == filter,
                onClick = { update { it.copy(filter = filter) } },
                label = { Text(stringResource(filterLabel(filter))) },
            )
        }
    }
}

@Composable
private fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 12.dp).fillMaxWidth(0.28f))
        Slider(value = value, onValueChange = onChange, valueRange = range, modifier = Modifier.weight(1f))
    }
}
