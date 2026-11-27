package com.bookreader.app.data.file

import androidx.core.text.HtmlCompat
import java.io.File
import java.net.URLDecoder
import java.util.zip.ZipFile

/**
 * Minimal EPUB reader: container.xml -> OPF -> metadata, manifest and spine.
 * Regular expressions are enough for the well-formed XML that EPUB files contain.
 */
object EpubParser {

    data class Metadata(val title: String?, val author: String?, val coverBytes: ByteArray?)

    private data class Package(
        val baseDir: String,
        val opf: String,
        val manifest: Map<String, ManifestItem>,
        val spine: List<String>,
    )

    private data class ManifestItem(val id: String, val href: String, val mediaType: String, val properties: String)

    fun readMetadata(file: File): Metadata = ZipFile(file).use { zip ->
        val pkg = readPackage(zip)
        val title = firstTag(pkg.opf, "dc:title")
        val author = firstTag(pkg.opf, "dc:creator")
        val coverItem = pkg.manifest.values.firstOrNull { it.properties.contains("cover-image") }
            ?: Regex("""<meta\b[^>]*name="cover"[^>]*content="([^"]+)"""").find(pkg.opf)
                ?.groupValues?.get(1)?.let { pkg.manifest[it] }
            ?: Regex("""<meta\b[^>]*content="([^"]+)"[^>]*name="cover"""").find(pkg.opf)
                ?.groupValues?.get(1)?.let { pkg.manifest[it] }
        val cover = coverItem?.takeIf { it.mediaType.startsWith("image/") }?.let { item ->
            zip.getEntry(pkg.baseDir + item.href)?.let { entry -> zip.getInputStream(entry).use { it.readBytes() } }
        }
        Metadata(title, author, cover)
    }

    fun readText(file: File): String = ZipFile(file).use { zip ->
        val pkg = readPackage(zip)
        val sb = StringBuilder()
        for (idref in pkg.spine) {
            val item = pkg.manifest[idref] ?: continue
            if (!item.mediaType.contains("html")) continue
            val entry = zip.getEntry(pkg.baseDir + item.href) ?: continue
            val html = zip.getInputStream(entry).use { it.readBytes().toString(Charsets.UTF_8) }
            val chapter = htmlToText(html)
            if (chapter.isNotBlank()) {
                if (sb.isNotEmpty()) sb.append("\n\n")
                sb.append(chapter.trim())
            }
        }
        sb.toString()
    }

    private fun readPackage(zip: ZipFile): Package {
        val container = zip.getEntry("META-INF/container.xml")
            ?: throw IllegalArgumentException("Not an EPUB file")
        val containerXml = zip.getInputStream(container).use { it.readBytes().toString(Charsets.UTF_8) }
        val opfPath = Regex("""full-path="([^"]+)"""").find(containerXml)?.groupValues?.get(1)
            ?: throw IllegalArgumentException("OPF not found")
        val opf = zip.getInputStream(zip.getEntry(opfPath)).use { it.readBytes().toString(Charsets.UTF_8) }
        val baseDir = opfPath.substringBeforeLast('/', "").let { if (it.isEmpty()) "" else "$it/" }

        val manifest = Regex("""<item\b[^>]*>""").findAll(opf).mapNotNull { m ->
            val tag = m.value
            val id = attr(tag, "id") ?: return@mapNotNull null
            val href = attr(tag, "href") ?: return@mapNotNull null
            ManifestItem(id, URLDecoder.decode(href, "UTF-8"), attr(tag, "media-type") ?: "", attr(tag, "properties") ?: "")
        }.associateBy { it.id }

        val spine = Regex("""<itemref\b[^>]*idref="([^"]+)"""").findAll(opf).map { it.groupValues[1] }.toList()
        return Package(baseDir, opf, manifest, spine)
    }

    private fun attr(tag: String, name: String): String? =
        Regex("""\b$name\s*=\s*"([^"]*)"""").find(tag)?.groupValues?.get(1)

    private fun firstTag(xml: String, tag: String): String? =
        Regex("""<$tag\b[^>]*>(.*?)</$tag>""", RegexOption.DOT_MATCHES_ALL).find(xml)
            ?.groupValues?.get(1)?.let { HtmlCompat.fromHtml(it, HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim() }
            ?.takeIf { it.isNotEmpty() }

    /** Converts one XHTML chapter to plain text with paragraphs separated by line breaks. */
    fun htmlToText(html: String): String {
        val body = Regex("""<body\b[^>]*>(.*)</body>""", RegexOption.DOT_MATCHES_ALL).find(html)?.groupValues?.get(1) ?: html
        val cleaned = body
            .replace(Regex("""<(script|style)\b.*?</\1>""", RegexOption.DOT_MATCHES_ALL), "")
            .replace(Regex("""<img\b[^>]*>"""), "")
        val text = HtmlCompat.fromHtml(cleaned, HtmlCompat.FROM_HTML_MODE_COMPACT).toString()
        return text
            .replace(' ', ' ')
            .replace(Regex("""[ \t]+\n"""), "\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .replace("￼", "")
    }
}
