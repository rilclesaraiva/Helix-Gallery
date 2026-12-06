// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.core.designsystem.image

import android.net.Uri
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import coil3.SingletonImageLoader
import coil3.compose.LocalPlatformContext

/** Quantas telas à frente (no sentido da rolagem) e atrás ficam prontas. */
private const val SCREENS_AHEAD = 3
private const val SCREENS_BEHIND = 1

/**
 * Pré-carrega as miniaturas em volta do que está na tela: à frente no sentido da rolagem e um pouco atrás.
 * As que ficam longe não são mais tocadas e saem do cache sozinhas (as mais antigas saem primeiro),
 * como o cenário que deixa de ser desenhado atrás do jogador.
 *
 * @param uriAt endereço da foto no índice do item da grade, ou null se for título/outra coisa.
 */
@Composable
fun ThumbnailPrefetch(state: LazyGridState, itemCount: Int, uriAt: (Int) -> String?) {
    val context = LocalPlatformContext.current
    val currentUriAt by rememberUpdatedState(uriAt)
    val currentCount by rememberUpdatedState(itemCount)
    LaunchedEffect(state) {
        val loader = SingletonImageLoader.get(context)
        var lastFirst = -1
        var forward = true
        var done = IntRange.EMPTY
        snapshotFlow {
            val visible = state.layoutInfo.visibleItemsInfo
            if (visible.isEmpty()) null else visible.first().index to visible.last().index
        }.collect { range ->
            if (range == null) return@collect
            val (first, last) = range
            if (lastFirst >= 0 && first != lastFirst) forward = first > lastFirst
            lastFirst = first
            val screen = (last - first + 1).coerceAtLeast(1)
            val ahead = screen * SCREENS_AHEAD
            val behind = screen * SCREENS_BEHIND
            val from = (if (forward) first - behind else first - ahead).coerceAtLeast(0)
            val to = (if (forward) last + ahead else last + behind).coerceAtMost(currentCount - 1)
            if (to < from) return@collect
            // Do mais perto da tela para o mais longe, e só o que ainda não foi pedido.
            val order = if (forward) (first..to) + (from until first).reversed() else (from..last).reversed() + (last + 1..to)
            for (index in order) {
                if (index in done) continue
                val uri = currentUriAt(index)?.let(Uri::parse)?.takeIf { it.isMediaStore() } ?: continue
                loader.enqueue(thumbnailRequest(context, uri))
            }
            done = from..to
        }
    }
}
