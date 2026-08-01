package ru.alexeystarchikov.moneywallet.helpers

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FtsQueryBuilderUnitTest {

    @Test
    fun `single word becomes a prefix token`() {
        assertEquals("foo*", buildFtsQuery("foo"))
    }

    @Test
    fun `multiple words each become a prefix token`() {
        assertEquals("foo* bar*", buildFtsQuery("foo bar"))
    }

    @Test
    fun `extra whitespace between words is collapsed`() {
        assertEquals("foo* bar*", buildFtsQuery("  foo   bar  "))
    }

    @Test
    fun `special characters are replaced with spaces so tokens split`() {
        assertEquals("foo* bar*", buildFtsQuery("foo:bar"))
    }

    @Test
    fun `parentheses are replaced with spaces`() {
        assertEquals("foo* bar*", buildFtsQuery("foo(bar)"))
    }

    @Test
    fun `single quotes are stripped without inserting a space`() {
        assertEquals("obrien*", buildFtsQuery("o'brien"))
    }

    @Test
    fun `double quotes are stripped`() {
        assertEquals("foo* bar*", buildFtsQuery("\"foo bar\""))
    }

    @Test
    fun `blank input returns null`() {
        assertNull(buildFtsQuery("   "))
    }

    @Test
    fun `empty input returns null`() {
        assertNull(buildFtsQuery(""))
    }

    @Test
    fun `cyrillic words each become a prefix token`() {
        assertEquals("Мой* проект*", buildFtsQuery("Мой проект"))
    }
}
