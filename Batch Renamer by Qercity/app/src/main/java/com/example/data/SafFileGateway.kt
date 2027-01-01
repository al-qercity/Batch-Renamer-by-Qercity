package com.example.data

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.example.domain.FileItem
import com.example.domain.FileRenameGateway
import com.example.domain.RenameOpResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class LoadedSource(
    val label: String,
    val treeUri: String?,
    val isMultiPick: Boolean,
    val files: List<FileItem>,
    val skippedFolders: Int = 0
)

/**
 * Storage Access Framework implementation using direct DocumentsContract queries
 * for fast bulk loading of thousands of files without requesting all-files access.
 */
class SafFileGateway(private val context: Context) : FileRenameGateway {

    private val resolver: ContentResolver = context.contentResolver

    fun tryTakePersistablePermission(uri: Uri, flags: Int) {
        val takeFlags = flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        if (takeFlags != 0) {
            runCatching {
                resolver.takePersistableUriPermission(uri, takeFlags)
            }
        }
    }

    suspend fun loadFolder(
        treeUri: Uri,
        includeSubfolders: Boolean,
        onCountUpdate: ((Int) -> Unit)? = null
    ): LoadedSource = withContext(Dispatchers.IO) {
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        val folderLabel = queryFolderDisplayName(treeUri, rootDocId) ?: "Selected Folder"
        val files = ArrayList<FileItem>()
        val visitedDirs = HashSet<String>()

        val queue = ArrayDeque<Pair<String, String>>()
        queue.add(rootDocId to "")

        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )

        var counter = 0
        while (queue.isNotEmpty()) {
            val (dirDocId, relativePath) = queue.removeFirst()
            if (!visitedDirs.add(dirDocId)) continue

            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, dirDocId)
            val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, dirDocId).toString()

            runCatching {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                    while (cursor.moveToNext()) {
                        val docId = if (idCol >= 0) cursor.getString(idCol) else continue
                        val name = if (nameCol >= 0) cursor.getString(nameCol) else continue
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "" else ""
                        val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L
                        val mod = if (modCol >= 0 && !cursor.isNull(modCol)) cursor.getLong(modCol) else 0L

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            if (includeSubfolders) {
                                val nextRel = if (relativePath.isEmpty()) name else "$relativePath/$name"
                                queue.add(docId to nextRel)
                            }
                        } else {
                            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId).toString()
                            files.add(
                                FileItem(
                                    documentUri = docUri,
                                    parentKey = parentDocUri,
                                    relativeFolder = relativePath,
                                    originalName = name,
                                    sizeBytes = size,
                                    lastModifiedMs = mod,
                                    mimeType = mime,
                                    isSelected = true
                                )
                            )
                            counter++
                            if (counter % 100 == 0) {
                                onCountUpdate?.invoke(counter)
                            }
                        }
                    }
                }
            }
        }

        onCountUpdate?.invoke(files.size)
        LoadedSource(
            label = folderLabel,
            treeUri = treeUri.toString(),
            isMultiPick = false,
            files = files
        )
    }

    suspend fun loadMultipleFiles(uris: List<Uri>): LoadedSource = withContext(Dispatchers.IO) {
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        val files = ArrayList<FileItem>(uris.size)
        val seen = HashSet<String>()

        for (uri in uris) {
            val uriStr = uri.toString()
            if (!seen.add(uriStr)) continue
            runCatching {
                resolver.query(uri, projection, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                        val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                        val sizeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                        val modCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                        val name = if (nameCol >= 0) cursor.getString(nameCol) else return@use
                        val mime = if (mimeCol >= 0) cursor.getString(mimeCol) ?: "" else ""
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) return@use
                        val size = if (sizeCol >= 0 && !cursor.isNull(sizeCol)) cursor.getLong(sizeCol) else 0L
                        val mod = if (modCol >= 0 && !cursor.isNull(modCol)) cursor.getLong(modCol) else 0L

                        val parentBucket = deriveParentBucket(uri)
                        files.add(
                            FileItem(
                                documentUri = uriStr,
                                parentKey = parentBucket,
                                relativeFolder = "",
                                originalName = name,
                                sizeBytes = size,
                                lastModifiedMs = mod,
                                mimeType = mime,
                                isSelected = true
                            )
                        )
                    }
                }
            }
        }

        val label = if (files.size == 1) "1 picked file" else "${files.size} picked files"
        LoadedSource(
            label = label,
            treeUri = null,
            isMultiPick = true,
            files = files
        )
    }

    override suspend fun getDisplayName(documentUri: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val uri = Uri.parse(documentUri)
            resolver.query(
                uri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val col = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (col >= 0) cursor.getString(col) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    override suspend fun listSiblingNames(parentKey: String): Set<String> = withContext(Dispatchers.IO) {
        if (!parentKey.startsWith("content://")) return@withContext emptySet()
        runCatching {
            val parentUri = Uri.parse(parentKey)
            val treeId = DocumentsContract.getTreeDocumentId(parentUri)
            val docId = DocumentsContract.getDocumentId(parentUri)
            val treeUri = DocumentsContract.buildTreeDocumentUri(parentUri.authority, treeId)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
            val names = HashSet<String>()
            resolver.query(
                childrenUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    if (nameCol >= 0) cursor.getString(nameCol)?.let { names.add(it) }
                }
            }
            names
        }.getOrElse { emptySet() }
    }

    override suspend fun renameDocument(documentUri: String, newDisplayName: String): RenameOpResult =
        withContext(Dispatchers.IO) {
            try {
                val uri = Uri.parse(documentUri)
                val updated = DocumentsContract.renameDocument(resolver, uri, newDisplayName)
                if (updated != null) {
                    RenameOpResult.Success(updated.toString())
                } else {
                    RenameOpResult.Failure("Storage provider refused to rename file")
                }
            } catch (sec: SecurityException) {
                RenameOpResult.Failure("Permission expired for this file")
            } catch (ex: Exception) {
                RenameOpResult.Failure(ex.localizedMessage ?: "Rename failed")
            }
        }

    suspend fun canAccessUri(documentUri: String): Boolean = getDisplayName(documentUri) != null

    private fun queryFolderDisplayName(treeUri: Uri, rootDocId: String): String? {
        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
        return runCatching {
            resolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val col = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    if (col >= 0) cursor.getString(col) else null
                } else {
                    null
                }
            }
        }.getOrNull() ?: rootDocId.substringAfterLast(':').substringAfterLast('/').takeIf { it.isNotBlank() }
    }

    private fun deriveParentBucket(uri: Uri): String {
        val id = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
        if (id != null && '/' in id) {
            return "multi:${uri.authority}:${id.substringBeforeLast('/')}"
        }
        return "multi:${uri.authority ?: "unknown"}"
    }
}
