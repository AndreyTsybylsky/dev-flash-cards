package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

data class ChapterSummary(
    val id: String, // file path for local, Document URI for Drive
    val title: String
)

object CourseManager {

    fun unpackZip(context: Context, zipUri: Uri, courseId: String): File {
        val destDir = File(context.filesDir, "courses/$courseId")
        if (destDir.exists()) destDir.deleteRecursively()
        destDir.mkdirs()

        context.contentResolver.openInputStream(zipUri)?.use { inputStream ->
            ZipInputStream(inputStream).use { zipInputStream ->
                var entry = zipInputStream.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory && !entry.name.contains("__MACOSX")) {
                        val file = File(destDir, entry.name)
                        file.parentFile?.mkdirs()
                        FileOutputStream(file).use { output ->
                            zipInputStream.copyTo(output)
                        }
                    }
                    zipInputStream.closeEntry()
                    entry = zipInputStream.nextEntry
                }
            }
        }
        return destDir
    }

    fun listLocalChapters(context: Context, courseId: String): List<ChapterSummary> {
        val dir = File(context.filesDir, "courses/$courseId")
        if (!dir.exists()) return emptyList()
        val files = dir.listFiles() ?: return emptyList()
        return files
            .filter { it.isFile && it.name.endsWith(".md", ignoreCase = true) }
            .map { file ->
                ChapterSummary(
                    id = file.absolutePath,
                    title = file.name.removeSuffix(".md").replace("_", " ").replace("-", " ")
                )
            }
            .sortedBy { it.title }
    }

    fun readLocalChapter(path: String): String {
        val file = File(path)
        return if (file.exists()) {
            file.readText()
        } else {
            "Файл главы не найден: $path"
        }
    }

    fun listDriveChapters(context: Context, treeUriStr: String): List<ChapterSummary> {
        val childrenList = mutableListOf<ChapterSummary>()
        try {
            val treeUri = Uri.parse(treeUriStr)
            val documentId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)

            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )

            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)

                while (cursor.moveToNext()) {
                    val childId = cursor.getString(idCol)
                    val name = cursor.getString(nameCol)
                    val mime = cursor.getString(mimeCol)

                    if (name.endsWith(".md", ignoreCase = true) || mime == "text/markdown" || mime == "text/plain") {
                        val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                        val title = name.removeSuffix(".md").replace("_", " ").replace("-", " ")
                        childrenList.add(ChapterSummary(id = childUri.toString(), title = title))
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return childrenList.sortedBy { it.title }
    }

    fun readDriveChapter(context: Context, uriStr: String): String {
        return try {
            val uri = Uri.parse(uriStr)
            context.contentResolver.openInputStream(uri)?.use { stream ->
                stream.bufferedReader().use { it.readText() }
            } ?: "Не удалось загрузить содержимое главы из Google Drive (пустой поток)."
        } catch (e: Exception) {
            "Ошибка чтения файла Google Drive: ${e.localizedMessage}"
        }
    }
}
