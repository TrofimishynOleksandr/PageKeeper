package com.bookreader.app

import com.bookreader.app.ui.reader.Paginator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaginatorTest {

    private val text = (1..200).joinToString("\n") { "Абзац номер $it. " + "слово ".repeat(30).trim() }

    @Test
    fun pagesCoverWholeTextWithoutGapsOrOverlaps() {
        val starts = Paginator.paginate(text, 1000)
        assertEquals(0, starts.first())
        assertTrue(starts.zipWithNext().all { (a, b) -> b > a && b - a <= 1000 })
        assertTrue(starts.last() < text.length)
    }

    @Test
    fun pageOfFindsThePageContainingPosition() {
        val starts = listOf(0, 100, 250, 400)
        assertEquals(0, Paginator.pageOf(starts, 0))
        assertEquals(0, Paginator.pageOf(starts, 99))
        assertEquals(1, Paginator.pageOf(starts, 100))
        assertEquals(2, Paginator.pageOf(starts, 399))
        assertEquals(3, Paginator.pageOf(starts, 10_000))
    }

    @Test
    fun emptyTextHasOnePage() {
        assertEquals(listOf(0), Paginator.paginate("", 500))
    }
}
