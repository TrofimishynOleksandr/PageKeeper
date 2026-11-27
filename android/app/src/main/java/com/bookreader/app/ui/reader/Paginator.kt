package com.bookreader.app.ui.reader

/**
 * Splits the book text into pages of roughly [charsPerPage] characters, breaking at a paragraph end or a space.
 * Returns the start offset of every page. Pages depend on the font size and screen size, so the reading
 * position is stored as a character offset, not a page number.
 */
object Paginator {

    fun paginate(text: String, charsPerPage: Int): List<Int> {
        if (text.isEmpty()) return listOf(0)
        val size = charsPerPage.coerceAtLeast(200)
        val starts = ArrayList<Int>(text.length / size + 1)
        var start = 0
        while (start < text.length) {
            starts.add(start)
            var end = (start + size).coerceAtMost(text.length)
            if (end < text.length) {
                val minEnd = start + size * 6 / 10
                val paragraph = text.lastIndexOf('\n', end - 1)
                val space = text.lastIndexOf(' ', end - 1)
                end = when {
                    paragraph >= minEnd -> paragraph + 1
                    space >= minEnd -> space + 1
                    else -> end
                }
            }
            start = end
            // do not start a page with line breaks
            while (start < text.length && text[start] == '\n') start++
        }
        return starts
    }

    /** Index of the page that contains [position]. */
    fun pageOf(starts: List<Int>, position: Int): Int {
        var lo = 0
        var hi = starts.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (starts[mid] <= position) lo = mid else hi = mid - 1
        }
        return lo
    }
}
