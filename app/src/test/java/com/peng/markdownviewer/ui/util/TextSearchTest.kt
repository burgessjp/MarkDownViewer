package com.peng.markdownviewer.ui.util

import org.junit.Assert.assertEquals
import org.junit.Test

class TextSearchTest {

    @Test
    fun `findMatches returns all case-insensitive offsets`() {
        val text = "Hello world, hello Markdown. HELLO again"
        assertEquals(listOf(0, 13, 29), findMatches(text, "hello"))
    }

    @Test
    fun `findMatches returns empty for blank query`() {
        assertEquals(emptyList<Int>(), findMatches("some text", ""))
        assertEquals(emptyList<Int>(), findMatches("some text", "   "))
    }

    @Test
    fun `findMatches returns empty when not found`() {
        assertEquals(emptyList<Int>(), findMatches("abcdef", "xyz"))
    }

    @Test
    fun `findMatches handles overlapping-free sequential matches`() {
        assertEquals(listOf(0, 2, 4), findMatches("aaaaaa", "aa"))
    }

    @Test
    fun `findMatches supports CJK text`() {
        assertEquals(listOf(0, 4, 7), findMatches("你好世界你好呀你好", "你好"))
    }
}
