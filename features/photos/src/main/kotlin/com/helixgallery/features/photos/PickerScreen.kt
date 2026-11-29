// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.features.photos

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.helixgallery.core.designsystem.component.HelixFloatingBackButton
import com.helixgallery.core.designsystem.component.HelixLoading
import com.helixgallery.core.designsystem.component.HelixPageTitle
import com.helixgallery.core.designsystem.component.MediaGrid
import com.helixgallery.core.model.GridEntry
import com.helixgallery.core.model.MediaItem
import com.helixgallery.core.model.mimeMatches
import com.helixgallery.data.media.MediaData

/**
 * Escolher fotos e vídeos para outro app ("Abrir de" no app Arquivos, anexar, etc.): a grade da galeria com filtro
 * por álbum. Com [allowMultiple], tocar marca e "Selecionar" entrega todas; sem ele, tocar entrega a foto na hora.
 * [mimeFilters] limita os tipos que o app que pediu aceita.
 */
@Composable
fun PickerScreen(
    allowMultiple: Boolean,
    mimeFilters: List<String>,
    onPicked: (List<MediaItem>) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val mediaState by remember { MediaData.repository(context).state }.collectAsStateWithLifecycle()
    var bucket by remember { mutableStateOf<Long?>(null) }
    var selected by remember { mutableStateOf(listOf<Long>()) }

    val allowed = remember(mediaState.items, mimeFilters) { mediaState.items.filter { mimeMatches(mimeFilters, it.mimeType) } }
    val albums = remember(allowed) { allowed.distinctBy { it.bucketId }.sortedBy { it.bucketName.lowercase() } }
    val items = remember(allowed, bucket) { if (bucket == null) allowed else allowed.filter { it.bucketId == bucket } }
    val entries = remember(items) { items.map { GridEntry.Media(it) } }

    fun toggle(item: MediaItem) {
        selected = if (item.id in selected) selected - item.id else selected + item.id
    }

    val title: @Composable () -> Unit = {
        Column {
            HelixPageTitle(stringResource(R.string.picker_title), hasBack = true)
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = bucket == null,
                    onClick = { bucket = null },
                    label = { Text(stringResource(R.string.picker_all)) },
                )
                albums.forEach { album ->
                    FilterChip(
                        selected = bucket == album.bucketId,
                        onClick = { bucket = album.bucketId },
                        label = { Text(album.bucketName) },
                    )
                }
            }
        }
    }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        when {
            !mediaState.loaded -> HelixLoading()
            items.isEmpty() -> Column {
                title()
                Text(
                    stringResource(R.string.picker_empty),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(32.dp),
                )
            }
            else -> MediaGrid(
                entries = entries,
                columns = 3,
                selectedIds = selected.toSet(),
                onOpen = { if (allowMultiple) toggle(it) else onPicked(listOf(it)) },
                onToggleSelect = { if (allowMultiple) toggle(it) },
                contentPadding = PaddingValues(bottom = 112.dp),
                header = title,
            )
        }
        HelixFloatingBackButton(onClick = onCancel, modifier = Modifier.align(Alignment.TopStart))
        if (allowMultiple && selected.isNotEmpty()) {
            Button(
                onClick = {
                    val byId = allowed.associateBy { it.id }
                    onPicked(selected.mapNotNull { byId[it] })
                },
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp),
            ) {
                Text(stringResource(R.string.picker_done, selected.size))
            }
        }
    }
}
