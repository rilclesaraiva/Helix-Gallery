// Helix Gallery — Copyright (C) 2026 rilclesaraiva — licenciado sob GNU GPLv3.
// Texto completo: https://github.com/rilclesaraiva/Helix-Gallery/blob/main/LICENSE

package com.helixgallery.app

import android.content.ContentResolver
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Point
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import com.helixgallery.core.model.MediaItem
import com.helixgallery.data.media.DocFile
import com.helixgallery.data.media.DocFolder
import com.helixgallery.data.media.DocNode
import com.helixgallery.data.media.DocumentTree
import com.helixgallery.data.media.MediaData
import java.io.FileNotFoundException

/**
 * Faz o Helix Gallery aparecer no app Arquivos e nos seletores do Android ("Abrir de"): uma pasta por álbum, com
 * as fotos e os vídeos. É só leitura, e só entrega um arquivo a outro app quando a pessoa o escolhe lá. Quem
 * pode falar com este provedor é o sistema (`MANAGE_DOCUMENTS`), nunca outro app direto.
 */
class HelixDocumentsProvider : DocumentsProvider() {
    private data class Snapshot(val atMs: Long, val items: List<MediaItem>)

    @Volatile
    private var cached: Snapshot? = null

    private fun ctx() = checkNotNull(context) { "Provider without context" }

    /** A lista atual; reaproveitada por alguns segundos, porque o Arquivos faz muitas perguntas seguidas. */
    private fun items(): List<MediaItem> {
        val now = System.currentTimeMillis()
        cached?.let { if (now - it.atMs < CACHE_MS) return it.items }
        val fresh = MediaData.repository(ctx()).snapshot().items
        cached = Snapshot(now, fresh)
        return fresh
    }

    private fun rootName(): String = ctx().getString(R.string.app_name)

    override fun onCreate(): Boolean = true

    override fun queryRoots(projection: Array<out String>?): Cursor {
        val cursor = MatrixCursor(ROOT_COLUMNS)
        cursor.addRow(
            arrayOf<Any?>(
                ROOT_ID,
                Root.FLAG_LOCAL_ONLY or Root.FLAG_SUPPORTS_IS_CHILD,
                R.mipmap.ic_launcher,
                rootName(),
                ctx().getString(R.string.documents_root_summary),
                DocumentTree.ROOT_ID,
                "image/*\nvideo/*",
            ),
        )
        return cursor
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        val node = DocumentTree.find(documentId, items(), rootName()) ?: throw FileNotFoundException(documentId)
        return MatrixCursor(DOCUMENT_COLUMNS).also { it.addNode(node) }
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val kids = DocumentTree.children(parentDocumentId, items()) ?: throw FileNotFoundException(parentDocumentId)
        return MatrixCursor(DOCUMENT_COLUMNS).also { cursor -> kids.forEach { cursor.addNode(it) } }
    }

    override fun isChildDocument(parentDocumentId: String, documentId: String): Boolean =
        DocumentTree.isChild(parentDocumentId, documentId, items())

    override fun openDocument(documentId: String, mode: String, signal: CancellationSignal?): ParcelFileDescriptor {
        if (mode != "r") throw SecurityException("Helix Gallery only shares files for reading.")
        val file = DocumentTree.find(documentId, items(), rootName()) as? DocFile ?: throw FileNotFoundException(documentId)
        return ctx().contentResolver.openFileDescriptor(Uri.parse(file.uri), "r", signal)
            ?: throw FileNotFoundException(documentId)
    }

    override fun openDocumentThumbnail(
        documentId: String,
        sizeHint: Point,
        signal: CancellationSignal?,
    ): AssetFileDescriptor {
        val file = DocumentTree.find(documentId, items(), rootName()) as? DocFile ?: throw FileNotFoundException(documentId)
        val options = Bundle().apply { putParcelable(ContentResolver.EXTRA_SIZE, sizeHint) }
        return ctx().contentResolver.openTypedAssetFileDescriptor(Uri.parse(file.uri), "image/*", options, signal)
            ?: throw FileNotFoundException(documentId)
    }

    private fun MatrixCursor.addNode(node: DocNode) {
        when (node) {
            is DocFolder -> addRow(arrayOf<Any?>(node.id, node.name, Document.MIME_TYPE_DIR, 0, node.lastModified, null))
            is DocFile -> addRow(
                arrayOf<Any?>(node.id, node.name, node.mimeType, Document.FLAG_SUPPORTS_THUMBNAIL, node.lastModified, node.sizeBytes),
            )
        }
    }

    private companion object {
        const val ROOT_ID = "helix"
        const val CACHE_MS = 5_000L

        /** A ordem das colunas segue o `addRow` de [queryRoots]. */
        val ROOT_COLUMNS = arrayOf(
            Root.COLUMN_ROOT_ID, Root.COLUMN_FLAGS, Root.COLUMN_ICON, Root.COLUMN_TITLE,
            Root.COLUMN_SUMMARY, Root.COLUMN_DOCUMENT_ID, Root.COLUMN_MIME_TYPES,
        )

        /** A ordem das colunas segue [addNode]: id, nome, tipo, flags, data, tamanho. */
        val DOCUMENT_COLUMNS = arrayOf(
            Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE,
            Document.COLUMN_FLAGS, Document.COLUMN_LAST_MODIFIED, Document.COLUMN_SIZE,
        )
    }
}
