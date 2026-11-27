package com.bookreader.app.data.file

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.security.MessageDigest
import java.util.Locale

/** Result of importing a file into the app's private storage. */
data class ImportedFile(
    val fingerprint: String,
    val title: String,
    val author: String?,
    val format: String,
    val filePath: String,
    val coverPath: String?,
)

class UnsupportedBookException(message: String) : Exception(message)

/** Copies book files into internal storage, parses TXT / EPUB and stores covers. */
class BookFileManager(private val context: Context) {

    private val booksDir = File(context.filesDir, "books").apply { mkdirs() }
    private val coversDir = File(context.filesDir, "covers").apply { mkdirs() }

    /** Copies the picked file, computing its SHA-256 on the way, and reads title/author/cover. */
    fun import(uri: Uri): ImportedFile {
        val displayName = queryDisplayName(uri) ?: "book"
        val format = when (displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
            "txt" -> "TXT"
            "epub" -> "EPUB"
            else -> throw UnsupportedBookException("Підтримуються лише файли TXT та EPUB")
        }

        val tmp = File(booksDir, "import-${System.nanoTime()}.tmp")
        val digest = MessageDigest.getInstance("SHA-256")
        val input = context.contentResolver.openInputStream(uri)
            ?: throw UnsupportedBookException("Не вдалося відкрити файл")
        input.use { inp ->
            tmp.outputStream().use { out ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = inp.read(buffer)
                    if (read < 0) break
                    digest.update(buffer, 0, read)
                    out.write(buffer, 0, read)
                }
            }
        }
        val fingerprint = digest.digest().joinToString("") { "%02x".format(it) }
        val target = File(booksDir, "$fingerprint.${format.lowercase(Locale.ROOT)}")
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
            tmp.copyTo(target, overwrite = true)
            tmp.delete()
        }

        return try {
            if (format == "EPUB") {
                val meta = EpubParser.readMetadata(target)
                val cover = meta.coverBytes?.let { bytes ->
                    File(coversDir, "$fingerprint.img").apply { writeBytes(bytes) }.absolutePath
                }
                ImportedFile(fingerprint, meta.title ?: displayName.substringBeforeLast('.'), meta.author,
                    format, target.absolutePath, cover)
            } else {
                ImportedFile(fingerprint, displayName.substringBeforeLast('.'), null, format, target.absolutePath, null)
            }
        } catch (e: Exception) {
            target.delete()
            throw UnsupportedBookException("Файл пошкоджений або має невідомий формат")
        }
    }

    /** Full text of the book; EPUB chapters are joined with blank lines. */
    fun loadText(filePath: String, format: String): String {
        val file = File(filePath)
        return if (format == "EPUB") EpubParser.readText(file) else decodeText(file.readBytes())
    }

    fun saveCover(fingerprint: String, bytes: ByteArray): String =
        File(coversDir, "$fingerprint.img").apply { writeBytes(bytes) }.absolutePath

    fun deleteFiles(filePath: String, coverPath: String?) {
        File(filePath).delete()
        coverPath?.let { File(it).delete() }
    }

    private fun queryDisplayName(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        } ?: uri.lastPathSegment

    companion object {
        /** UTF-8 first; Ukrainian TXT files are often in Windows-1251. */
        fun decodeText(bytes: ByteArray): String {
            val start = if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() &&
                bytes[2] == 0xBF.toByte()) 3 else 0
            val buffer = ByteBuffer.wrap(bytes, start, bytes.size - start)
            return try {
                Charsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(buffer).toString()
            } catch (e: CharacterCodingException) {
                String(bytes, Charset.forName("windows-1251"))
            }.replace("\r\n", "\n")
        }
    }
}
