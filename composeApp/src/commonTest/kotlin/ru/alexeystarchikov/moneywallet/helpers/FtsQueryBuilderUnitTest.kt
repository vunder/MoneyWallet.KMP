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
    fun `quoted phrase becomes an exact FTS5 phrase literal`() {
        assertEquals("\"my project\"", buildFtsQuery("\"my project\""))
    }

    @Test
    fun `quoted phrase mixed with an unquoted word`() {
        assertEquals("\"my project\" foo*", buildFtsQuery("\"my project\" foo"))
    }

    @Test
    fun `multiple quoted phrases combine with AND`() {
        assertEquals(
            "\"Project A\" \"Category B\"",
            buildFtsQuery("\"Project A\" \"Category B\"")
        )
    }

    @Test
    fun `unmatched quote is stripped and words fall back to prefix tokens`() {
        assertEquals("unclosed* quote*", buildFtsQuery("\"unclosed quote"))
    }

    @Test
    fun `single quote inside a phrase is stripped without a space`() {
        assertEquals("\"OBrien\"", buildFtsQuery("\"O'Brien\""))
    }

    @Test
    fun `special characters inside a phrase are replaced with spaces`() {
        assertEquals("\"foo bar\"", buildFtsQuery("\"foo:bar\""))
    }

    @Test
    fun `empty quoted phrase is ignored`() {
        assertEquals("foo*", buildFtsQuery("\"\" foo"))
    }

    @Test
    fun `cyrillic quoted phrase mixed with an unquoted word`() {
        assertEquals("\"Мой проект\" расход*", buildFtsQuery("\"Мой проект\" расход"))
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
