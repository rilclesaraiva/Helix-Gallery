// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.core.designsystem.component

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import coil3.size.Precision
import coil3.size.Size
import com.helixgallery.core.designsystem.image.THUMBNAIL_SIDE
import com.helixgallery.core.designsystem.image.ThumbnailData
import com.helixgallery.core.designsystem.image.isMediaStore

/**
 * Imagem de uma foto ou de um quadro de vídeo. Só o design system conhece o Coil:
 * as telas passam o endereço (content://) e recebem a imagem já reduzida ao tamanho
 * em que aparece.
 */
@Composable
fun HelixImage(
    uri: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    contentDescription: String? = null,
    /** Chamado quando a imagem carrega, com o tamanho dela (largura, altura) como aparece na tela (já com a rotação). */
    onImageSize: ((width: Float, height: Float) -> Unit)? = null,
    /** Miniatura (grades, cartões): vem da miniatura do sistema e fica no cache. `false` carrega a foto inteira (visualizador). */
    thumbnail: Boolean = true,
) {
    val context = LocalPlatformContext.current
    val parsed = remember(uri) { Uri.parse(uri) }
    val model: Any = remember(parsed, thumbnail) {
        if (thumbnail && parsed.isMediaStore()) {
            ImageRequest.Builder(context)
                .data(ThumbnailData(parsed))
                .size(Size(THUMBNAIL_SIDE, THUMBNAIL_SIDE))
                .precision(Precision.INEXACT)
                .build()
        } else {
            parsed
        }
    }
    Box(modifier) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = Modifier.matchParentSize(),
            onSuccess = onImageSize?.let { callback ->
                { state: AsyncImagePainter.State.Success -> callback(state.painter.intrinsicSize.width, state.painter.intrinsicSize.height) }
            },
        )
    }
}
