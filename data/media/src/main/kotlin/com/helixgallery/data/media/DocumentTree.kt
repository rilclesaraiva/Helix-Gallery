// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.data.media

import com.helixgallery.core.model.MediaItem

/** Um item da árvore que o Helix mostra no seletor de arquivos do Android (só leitura). */
sealed interface DocNode {
    val id: String
    val name: String
    val lastModified: Long
}

data class DocFolder(override val id: String, override val name: String, override val lastModified: Long) : DocNode

data class DocFile(
    override val id: String,
    override val name: String,
    override val lastModified: Long,
    val mimeType: String,
    val sizeBytes: Long,
    /** Endereço `content://…` do arquivo no MediaStore. */
    val uri: String,
) : DocNode

/**
 * A árvore de arquivos do Helix para o app Arquivos do Android: a raiz tem uma pasta por álbum, e cada álbum
 * tem as fotos e os vídeos dele (os mais recentes primeiro). Só o que aparece na galeria entra (a lixeira não).
 */
object DocumentTree {
    const val ROOT_ID = "root"
    private const val ALBUM = "album:"
    private const val MEDIA = "media:"

    fun albumId(bucketId: Long): String = "$ALBUM$bucketId"

    fun mediaId(itemId: Long): String = "$MEDIA$itemId"

    private fun MediaItem.toFile() = DocFile(mediaId(id), displayName, takenMs, mimeType, sizeBytes, uri)

    private fun albums(items: List<MediaItem>): List<DocFolder> =
        items.groupBy { it.bucketId }
            .map { (bucket, list) ->
                DocFolder(albumId(bucket), list.first().bucketName, list.maxOf { it.takenMs })
            }
            .sortedBy { it.name.lowercase() }

    /** O item de [docId], ou null se não existir. [rootName] é o nome da pasta raiz. */
    fun find(docId: String, items: List<MediaItem>, rootName: String): DocNode? = when {
        docId == ROOT_ID -> DocFolder(ROOT_ID, rootName, items.maxOfOrNull { it.takenMs } ?: 0L)
        docId.startsWith(ALBUM) -> albums(items).firstOrNull { it.id == docId }
        docId.startsWith(MEDIA) -> docId.removePrefix(MEDIA).toLongOrNull()?.let { id ->
            items.firstOrNull { it.id == id }?.toFile()
        }
        else -> null
    }

    /** O que há dentro da pasta [docId]; null se ela não existe ou se [docId] é um arquivo. */
    fun children(docId: String, items: List<MediaItem>): List<DocNode>? = when {
        docId == ROOT_ID -> albums(items)
        docId.startsWith(ALBUM) -> {
            val bucket = docId.removePrefix(ALBUM).toLongOrNull()
            val inside = items.filter { it.bucketId == bucket }
            if (bucket == null || inside.isEmpty()) null else inside.sortedByDescending { it.takenMs }.map { it.toFile() }
        }
        else -> null
    }

    /** Se [docId] está dentro de [parentId] (direta ou indiretamente). */
    fun isChild(parentId: String, docId: String, items: List<MediaItem>): Boolean = when {
        parentId == docId -> false
        parentId == ROOT_ID -> find(docId, items, "") != null
        parentId.startsWith(ALBUM) -> children(parentId, items)?.any { it.id == docId } == true
        else -> false
    }
}
