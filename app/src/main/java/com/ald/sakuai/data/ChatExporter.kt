package com.ald.sakuai.data

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.ald.sakuai.domain.model.ChatMessage
import com.ald.sakuai.domain.transcript
import com.ald.sakuai.domain.transcriptText
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Turns a conversation into text or a PDF and hands it to Android's share sheet. Nothing is uploaded. */
@Singleton
class ChatExporter @Inject constructor(@ApplicationContext private val context: Context) {

    fun title(): String {
        val now = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.forLanguageTag("id-ID"))
            .format(Date())
        return "Chat Saku AI · $now"
    }

    /** Opens Android's share sheet; the app is in front, so starting it from here is allowed. */
    fun shareText(messages: List<ChatMessage>) = context.startActivity(textIntent(messages))

    suspend fun sharePdf(messages: List<ChatMessage>) {
        val intent = pdfIntent(messages)
        withContext(Dispatchers.Main) { context.startActivity(intent) }
    }

    /** A share sheet for the conversation as plain text. */
    private fun textIntent(messages: List<ChatMessage>): Intent {
        val title = title()
        val send = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, title)
            .putExtra(Intent.EXTRA_TEXT, transcriptText(title, messages))
        return Intent.createChooser(send, "Bagikan chat").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Writes an A4 PDF into the app's cache and returns a share sheet for it. */
    private suspend fun pdfIntent(messages: List<ChatMessage>): Intent = withContext(Dispatchers.IO) {
        val title = title()
        val folder = File(context.cacheDir, "exports").apply { mkdirs() }
        // One file at a time: an old export is replaced, so the cache does not grow.
        folder.listFiles()?.forEach { it.delete() }
        val file = File(folder, "chat-saku-ai.pdf")
        writePdf(file, title, messages)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/pdf")
            .putExtra(Intent.EXTRA_SUBJECT, title)
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        Intent.createChooser(send, "Simpan atau bagikan PDF")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    private fun writePdf(file: File, title: String, messages: List<ChatMessage>) {
        val pdf = PdfDocument()
        val titlePaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val namePaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply { textSize = 10.5f }
        val width = PAGE_WIDTH - 2 * MARGIN

        // Every block is a paragraph laid out once; long ones are split across pages by line.
        val blocks = buildList {
            add(layout(title, titlePaint, width) to 14f)
            transcript(messages).forEach { entry ->
                add(layout(entry.speaker, namePaint, width) to 2f)
                add(layout(entry.text, bodyPaint, width) to 12f)
            }
        }

        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var y = 0f

        fun newPage() {
            page?.let(pdf::finishPage)
            pageNumber++
            page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            y = MARGIN.toFloat()
        }

        newPage()
        for ((block, gapAfter) in blocks) {
            var line = 0
            while (line < block.lineCount) {
                if (y + block.lineHeight(line) > PAGE_HEIGHT - MARGIN) newPage()
                // Draw as many lines as fit on this page in one go.
                var last = line
                var height = 0f
                while (last < block.lineCount && y + height + block.lineHeight(last) <= PAGE_HEIGHT - MARGIN) {
                    height += block.lineHeight(last)
                    last++
                }
                if (last == line) { // a single line taller than a page: draw it anyway
                    height = block.lineHeight(line)
                    last = line + 1
                }
                val canvas = page!!.canvas
                canvas.save()
                canvas.translate(MARGIN.toFloat(), y - block.getLineTop(line))
                canvas.clipRect(0f, block.getLineTop(line).toFloat(), width.toFloat(), block.getLineTop(last).toFloat())
                block.draw(canvas)
                canvas.restore()
                y += height
                line = last
            }
            y += gapAfter
        }
        page?.let(pdf::finishPage)
        file.outputStream().use(pdf::writeTo)
        pdf.close()
    }

    private fun StaticLayout.lineHeight(line: Int): Float = (getLineBottom(line) - getLineTop(line)).toFloat()

    private fun layout(text: String, paint: TextPaint, width: Int): StaticLayout =
        StaticLayout.Builder.obtain(text, 0, text.length, paint, width)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(2f, 1f)
            .build()

    private companion object {
        // A4 in PostScript points.
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val MARGIN = 48
    }
}
