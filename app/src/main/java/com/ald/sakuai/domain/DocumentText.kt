package com.ald.sakuai.domain

import java.io.InputStream
import java.util.zip.ZipInputStream

/** Text pulled out of a file the user attached. */
data class Document(val name: String, val text: String, val truncated: Boolean) {
    val words: Int get() = text.split(' ', '\n', '\t').count { it.isNotBlank() }
}

/** Files whose bytes are already text. */
private val textExtensions = setOf(
    "txt", "md", "markdown", "csv", "tsv", "json", "xml", "yaml", "yml", "html", "htm", "log", "rtf",
    "kt", "java", "py", "js", "ts", "c", "cpp", "h", "cs", "go", "rs", "php", "rb", "sql", "sh", "ini", "toml",
)

fun extensionOf(name: String) = name.substringAfterLast('.', "").lowercase()

fun isTextFile(name: String) = extensionOf(name) in textExtensions

/** Keeps the tags out and the line breaks in. */
private fun stripXml(xml: String): String = xml
    // Indentation between tags is layout, not text.
    .replace(Regex(">\\s+<"), "><")
    .replace(Regex("<w:br\\b[^>]*/?>"), "\n")
    .replace(Regex("<w:tab\\b[^>]*/?>"), "\t")
    .replace("</w:p>", "\n")
    .replace(Regex("<[^>]+>"), "")
    .replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
    .replace("&quot;", "\"").replace("&apos;", "'")

/** A .docx is a zip; the words live in word/document.xml. */
fun docxText(input: InputStream): String {
    ZipInputStream(input).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            if (entry.name == "word/document.xml") return tidy(stripXml(zip.readBytes().decodeToString()))
        }
    }
    error("File Word ini tidak bisa dibaca.")
}

/** Blank lines and stray spaces only waste the model's context. */
fun tidy(text: String): String = text
    .replace("\r\n", "\n")
    .replace(' ', ' ')
    .lines().joinToString("\n") { it.trimEnd() }
    .replace(Regex("\n{3,}"), "\n\n")
    .trim()

/**
 * How many characters of a document fit, leaving room for the question and the answer.
 * Roughly 3.3 characters per token is safe for Indonesian and English alike.
 */
fun documentBudget(contextSize: Int, answerTokens: Int): Int =
    ((contextSize - answerTokens - 256).coerceAtLeast(256) * 3.3).toInt()

/** Cuts at a line break so a sentence is not left in half. */
fun fitDocument(name: String, text: String, budget: Int): Document {
    val clean = tidy(text)
    require(clean.isNotBlank()) { "File ini tidak berisi teks yang bisa dibaca." }
    if (clean.length <= budget) return Document(name, clean, truncated = false)
    val cut = clean.lastIndexOf('\n', budget).takeIf { it > budget / 2 } ?: budget
    return Document(name, clean.take(cut).trimEnd(), truncated = true)
}

/** What the model is shown: the file first, then the question. */
fun promptWith(document: Document, question: String): String = buildString {
    append("Isi file \"").append(document.name).append("\"")
    if (document.truncated) append(" (hanya bagian awal yang muat)")
    append(":\n\"\"\"\n").append(document.text).append("\n\"\"\"\n\n")
    append(question.ifBlank { "Ringkas isi file ini." })
}
