// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.data.media

import com.helixgallery.core.model.MediaItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentTreeTest {
    private fun item(id: Long, bucket: Long, bucketName: String, takenMs: Long, name: String = "f$id.jpg", video: Boolean = false) =
        MediaItem(
            id = id,
            uri = "content://media/external/file/$id",
            isVideo = video,
            displayName = name,
            mimeType = if (video) "video/mp4" else "image/jpeg",
            takenMs = takenMs,
            addedMs = takenMs,
            width = 10,
            height = 10,
            durationMs = 0,
            sizeBytes = 100L + id,
            bucketId = bucket,
            bucketName = bucketName,
            relativePath = "Pictures/$bucketName/",
            isFavorite = false,
        )

    private val items = listOf(
        item(1, 10, "Camera", 1_000),
        item(2, 10, "Camera", 3_000, video = true),
        item(3, 20, "bolo", 2_000),
    )

    @Test fun raizTemUmaPastaPorAlbumEmOrdemAlfabetica() {
        val kids = DocumentTree.children(DocumentTree.ROOT_ID, items)!!
        assertEquals(listOf("bolo", "Camera"), kids.map { it.name })
        assertTrue(kids.all { it is DocFolder })
    }

    @Test fun albumListaOsMaisRecentesPrimeiro() {
        val kids = DocumentTree.children(DocumentTree.albumId(10), items)!!
        assertEquals(listOf(DocumentTree.mediaId(2), DocumentTree.mediaId(1)), kids.map { it.id })
        assertEquals("video/mp4", (kids.first() as DocFile).mimeType)
    }

    @Test fun pastaDoAlbumGuardaAUltimaData() {
        val folder = DocumentTree.find(DocumentTree.albumId(10), items, "Helix") as DocFolder
        assertEquals(3_000L, folder.lastModified)
    }

    @Test fun arquivoTemDadosDoMediaStore() {
        val file = DocumentTree.find(DocumentTree.mediaId(3), items, "Helix") as DocFile
        assertEquals("f3.jpg", file.name)
        assertEquals(103L, file.sizeBytes)
        assertEquals("content://media/external/file/3", file.uri)
    }

    @Test fun raizUsaONomePedido() {
        assertEquals("Helix", DocumentTree.find(DocumentTree.ROOT_ID, items, "Helix")!!.name)
    }

    @Test fun idsDesconhecidosNaoExistem() {
        assertNull(DocumentTree.find("album:999", items, "Helix"))
        assertNull(DocumentTree.find("media:999", items, "Helix"))
        assertNull(DocumentTree.find("media:abc", items, "Helix"))
        assertNull(DocumentTree.find("outra:1", items, "Helix"))
        assertNull(DocumentTree.children("album:999", items))
        assertNull(DocumentTree.children(DocumentTree.mediaId(1), items))
    }

    @Test fun semFotosARaizFicaVazia() {
        assertEquals(emptyList<DocNode>(), DocumentTree.children(DocumentTree.ROOT_ID, emptyList()))
    }

    @Test fun isChildVeDentroDaPasta() {
        assertTrue(DocumentTree.isChild(DocumentTree.albumId(10), DocumentTree.mediaId(1), items))
        assertFalse(DocumentTree.isChild(DocumentTree.albumId(10), DocumentTree.mediaId(3), items))
        assertTrue(DocumentTree.isChild(DocumentTree.ROOT_ID, DocumentTree.mediaId(3), items))
        assertFalse(DocumentTree.isChild(DocumentTree.ROOT_ID, DocumentTree.ROOT_ID, items))
    }
}
