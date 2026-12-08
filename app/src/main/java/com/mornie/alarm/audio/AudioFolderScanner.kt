package com.mornie.alarm.audio

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.util.Locale

data class FolderTrack(val uri: Uri, val name: String)

/** Recursively scans a tree granted through the Storage Access Framework. */
object AudioFolderScanner {

    private val audioExtensions = setOf("mp3", "m4a", "aac", "wav", "flac", "ogg", "opus", "oga")

    fun scan(context: Context, treeUri: Uri, maxFiles: Int = 500, maxDepth: Int = 6): List<FolderTrack> {
        val rootId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return emptyList()
        val result = mutableListOf<FolderTrack>()
        val visited = mutableSetOf<String>()

        fun walk(documentId: String, depth: Int) {
            if (depth > maxDepth || result.size >= maxFiles || !visited.add(documentId)) return
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
            runCatching {
                context.contentResolver.query(
                    childrenUri,
                    arrayOf(
                        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                        DocumentsContract.Document.COLUMN_MIME_TYPE,
                    ),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    while (cursor.moveToNext() && result.size < maxFiles) {
                        val id = cursor.getString(0) ?: continue
                        val name = cursor.getString(1) ?: "Track"
                        val mime = cursor.getString(2) ?: ""
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            walk(id, depth + 1)
                        } else {
                            val extension = name.substringAfterLast('.', "").lowercase(Locale.US)
                            if (mime.startsWith("audio/") || extension in audioExtensions) {
                                val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                                result += FolderTrack(uri, name)
                            }
                        }
                    }
                }
            }
        }
        walk(rootId, 0)
        return result.sortedBy { it.name.lowercase(Locale.US) }
    }
}
