package com.ald.sakuai.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.ald.sakuai.domain.Document
import com.ald.sakuai.domain.docxText
import com.ald.sakuai.domain.extensionOf
import com.ald.sakuai.domain.fitDocument
import com.ald.sakuai.domain.isTextFile
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Turns a file the user picked into plain text. Nothing is copied or kept. */
@Singleton
class DocumentReader @Inject constructor(@ApplicationContext private val context: Context) {

    suspend fun read(uri: Uri, budget: Int): Document = withContext(Dispatchers.IO) {
        // Some file providers give no name; the address usually still ends in one.
        var name = uri.lastPathSegment?.substringAfterLast('/').orEmpty().ifBlank { "file" }
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME).takeIf { it >= 0 }?.let { name = cursor.getString(it) }
                cursor.getColumnIndex(OpenableColumns.SIZE).takeIf { it >= 0 }?.let { size = cursor.getLong(it) }
            }
        }
        // A huge file would fill memory long before the model could read it.
        require(size <= MAX_BYTES) { "File terlalu besar. Batasnya 20 MB." }

        val text = when {
            extensionOf(name) == "pdf" -> pdfText(uri)
            extensionOf(name) == "docx" -> open(uri).use(::docxText)
            isTextFile(name) -> open(uri).use { it.readBytes().decodeToString() }
            else -> error("Jenis file ini belum didukung. Coba PDF, Word, atau teks.")
        }
        fitDocument(name, text, budget)
    }

    private fun pdfText(uri: Uri): String = open(uri).use { input ->
        PDDocument.load(input).use { pdf ->
            require(!pdf.isEncrypted) { "PDF ini terkunci sandi." }
            val text = PDFTextStripper().getText(pdf)
            check(text.isNotBlank()) { "PDF ini berisi gambar hasil pindaian, bukan teks." }
            text
        }
    }

    private fun open(uri: Uri) =
        requireNotNull(context.contentResolver.openInputStream(uri)) { "File tidak bisa dibuka." }

    private companion object {
        const val MAX_BYTES = 20L * 1024 * 1024
    }
}
