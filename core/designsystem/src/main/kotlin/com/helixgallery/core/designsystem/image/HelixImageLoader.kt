// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.core.designsystem.image

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.asImage
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.key.Keyer
import coil3.memory.MemoryCache
import coil3.PlatformContext
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.size.Precision
import coil3.size.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lado (px) das miniaturas das grades: fixo, para que a mesma miniatura sirva a qualquer número de colunas. */
internal const val THUMBNAIL_SIDE = 320

/** Quantas telas de miniaturas cabem no cache (a tela, a janela à frente e a de trás). */
internal const val PREFETCH_SCREENS_IN_CACHE = 8

/** Miniatura de uma foto ou vídeo do MediaStore (pedida ao sistema, que a guarda em disco). */
internal data class ThumbnailData(val uri: Uri)

internal class ThumbnailKeyer : Keyer<ThumbnailData> {
    override fun key(data: ThumbnailData, options: Options): String = "thumb:${data.uri}"
}

/**
 * Lê a miniatura que o próprio Android já guarda em disco (`ContentResolver.loadThumbnail`): reabrir uma
 * miniatura que saiu do cache de memória custa milissegundos, em vez de decodificar a foto inteira de novo.
 */
internal class ThumbnailFetcher(private val data: ThumbnailData, private val options: Options) : Fetcher {
    override suspend fun fetch(): FetchResult = withContext(Dispatchers.IO) {
        val resolver = options.context.contentResolver
        val bitmap = runCatching {
            resolver.loadThumbnail(data.uri, android.util.Size(THUMBNAIL_SIDE, THUMBNAIL_SIDE), null)
        }.getOrNull() ?: decodeFallback(options.context, data.uri)
            ?: error("No thumbnail for ${data.uri}")
        ImageFetchResult(
            image = bitmap.asImage(shareable = true),
            isSampled = true,
            dataSource = coil3.decode.DataSource.DISK,
        )
    }

    private fun decodeFallback(context: Context, uri: Uri): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= THUMBNAIL_SIDE && bounds.outHeight / (sample * 2) >= THUMBNAIL_SIDE) sample *= 2
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
    }.getOrNull()

    class Factory : Fetcher.Factory<ThumbnailData> {
        override fun create(data: ThumbnailData, options: Options, imageLoader: ImageLoader): Fetcher =
            ThumbnailFetcher(data, options)
    }
}

/** O pedido de miniatura: o mesmo para a tela e para o pré-carregamento, assim os dois usam a mesma entrada do cache. */
internal fun thumbnailRequest(context: PlatformContext, uri: Uri): ImageRequest =
    ImageRequest.Builder(context)
        .data(ThumbnailData(uri))
        .size(Size(THUMBNAIL_SIDE, THUMBNAIL_SIDE))
        .precision(Precision.INEXACT)
        .build()

/** Fotos e vídeos do MediaStore usam a miniatura do sistema; o resto (cofre, arquivos) segue o caminho normal. */
internal fun Uri.isMediaStore(): Boolean = scheme == "content" && authority == "media"

/**
 * Prepara o carregador de imagens do app (chamar uma vez, em `Application.onCreate`): cache de memória maior
 * que o padrão do Coil e miniaturas vindas do sistema. Só o design system conhece o Coil.
 */
fun installHelixImageLoader(context: Context) {
    SingletonImageLoader.setSafe { platformContext ->
        ImageLoader.Builder(platformContext)
            .memoryCache {
                // Pela tela, não pela memória do aparelho: umas 8 telas de miniaturas (a janela do pré-carregamento),
                // com teto de 40% do orçamento de memória do app. Galeria gigante usa o mesmo que uma pequena.
                val metrics = platformContext.resources.displayMetrics
                val screenBytes = metrics.widthPixels.toLong() * metrics.heightPixels * 4
                val activityManager = platformContext.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                val ceiling = (activityManager.memoryClass * 1024L * 1024L * 0.4).toLong()
                MemoryCache.Builder().maxSizeBytes(minOf(screenBytes * PREFETCH_SCREENS_IN_CACHE, ceiling)).build()
            }
            .components {
                add(ThumbnailKeyer())
                add(ThumbnailFetcher.Factory())
            }
            .build()
    }
}
