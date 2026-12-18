package com.example.tools

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.data.model.SermonDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object SermonExportHelper {

    suspend fun exportToPdf(context: Context, sermon: SermonDraft): Result<File> = withContext(Dispatchers.IO) {
        try {
            val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
            val safeName = sermon.title.replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF_-]"), "_").take(40).ifBlank { "khutbah" }
            val file = File(exportsDir, "${safeName}_${System.currentTimeMillis()}.pdf")

            val document = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val margin = 44
            val contentWidth = pageWidth - margin * 2

            val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0A3929")
                textSize = 20f
                isFakeBoldText = true
            }
            val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1A1A1A")
                textSize = 13.5f
            }
            val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#8A6D1B")
                textSize = 10.5f
            }

            val fullText = buildString {
                appendLine(sermon.title)
                appendLine("Type: ${sermon.sermonType} | Estimated: ${sermon.estimatedMinutes} min | Status: ${sermon.verificationStatus}")
                if (sermon.aiGenerated) {
                    appendLine("Note: AI-Assisted Draft — Verify Quranic verses and Hadith grading before delivery.")
                }
                appendLine()
                appendLine("━━━ First Part (الخطبة الأولى) ━━━")
                appendLine(sermon.firstPart)
                if (sermon.secondPart.isNotBlank()) {
                    appendLine()
                    appendLine("━━━ Second Part (الخطبة الثانية) ━━━")
                    appendLine(sermon.secondPart)
                }
                if (sermon.quranReferences.isNotEmpty()) {
                    appendLine()
                    appendLine("Quran References:")
                    sermon.quranReferences.forEach { appendLine("• $it") }
                }
                if (sermon.hadithReferences.isNotEmpty()) {
                    appendLine()
                    appendLine("Hadith References:")
                    sermon.hadithReferences.forEach { appendLine("• $it") }
                }
            }

            val layout = StaticLayout.Builder.obtain(fullText, 0, fullText.length, bodyPaint, contentWidth)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(4f, 1.25f)
                .build()

            var lineIndex = 0
            var pageNumber = 1
            while (lineIndex < layout.lineCount) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas

                canvas.drawText("خُطَب | KHUTAB — Khateeb Studio", margin.toFloat(), 28f, titlePaint)
                canvas.drawText("Page $pageNumber", (pageWidth - margin - 50).toFloat(), 28f, notePaint)

                var yOffset = 52f
                while (lineIndex < layout.lineCount) {
                    val lineTop = layout.getLineTop(lineIndex)
                    val lineBottom = layout.getLineBottom(lineIndex)
                    val lineHeight = lineBottom - lineTop
                    if (yOffset + lineHeight > pageHeight - margin) break
                    val lineStart = layout.getLineStart(lineIndex)
                    val lineEnd = layout.getLineEnd(lineIndex)
                    val lineText = fullText.substring(lineStart, lineEnd).trimEnd('\n')
                    canvas.drawText(lineText, margin.toFloat(), yOffset + bodyPaint.textSize, bodyPaint)
                    yOffset += lineHeight
                    lineIndex++
                }
                document.finishPage(page)
                pageNumber++
            }

            FileOutputStream(file).use { document.writeTo(it) }
            document.close()
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportToDocx(context: Context, sermon: SermonDraft): Result<File> = withContext(Dispatchers.IO) {
        try {
            val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
            val safeName = sermon.title.replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF_-]"), "_").take(40).ifBlank { "khutbah" }
            val file = File(exportsDir, "${safeName}_${System.currentTimeMillis()}.docx")

            val paragraphs = buildList {
                add(sermon.title)
                add("Type: ${sermon.sermonType} | Duration: ${sermon.estimatedMinutes} min | Status: ${sermon.verificationStatus}")
                if (sermon.aiGenerated) {
                    add("Notice: AI-Assisted Draft — Verify all Quran and Hadith citations before delivery.")
                }
                add("")
                add("=== First Part (الخطبة الأولى) ===")
                addAll(sermon.firstPart.split("\n"))
                if (sermon.secondPart.isNotBlank()) {
                    add("")
                    add("=== Second Part (الخطبة الثانية) ===")
                    addAll(sermon.secondPart.split("\n"))
                }
                if (sermon.quranReferences.isNotEmpty()) {
                    add("")
                    add("Quran References:")
                    sermon.quranReferences.forEach { add("• $it") }
                }
                if (sermon.hadithReferences.isNotEmpty()) {
                    add("")
                    add("Hadith References:")
                    sermon.hadithReferences.forEach { add("• $it") }
                }
            }

            val xmlParagraphs = paragraphs.joinToString("\n") { line ->
                val escaped = line
                    .replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                "<w:p><w:r><w:t xml:space=\"preserve\">$escaped</w:t></w:r></w:p>"
            }

            val contentTypesXml = """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
                </Types>
            """.trimIndent()

            val relsXml = """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
                </Relationships>
            """.trimIndent()

            val documentXml = """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                  <w:body>
                    $xmlParagraphs
                    <w:sectPr/>
                  </w:body>
                </w:document>
            """.trimIndent()

            ZipOutputStream(FileOutputStream(file)).use { zip ->
                zip.putNextEntry(ZipEntry("[Content_Types].xml"))
                zip.write(contentTypesXml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                zip.putNextEntry(ZipEntry("_rels/.rels"))
                zip.write(relsXml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                zip.putNextEntry(ZipEntry("word/document.xml"))
                zip.write(documentXml.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            Result.success(file)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareExportedFile(context: Context, file: File, mimeType: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export Sermon"))
    }
}
