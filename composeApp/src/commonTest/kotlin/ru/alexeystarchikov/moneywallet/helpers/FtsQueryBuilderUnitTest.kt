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
    fun `decimal number with a dot is phrase-wrapped instead of crashing`() {
        assertEquals("\"12 50\"*", buildFtsQuery("12.50"))
    }

    @Test
    fun `decimal number with a comma is phrase-wrapped`() {
        assertEquals("\"12 50\"*", buildFtsQuery("12,50"))
    }

    @Test
    fun `non-numeric word with a dot is phrase-wrapped too`() {
        assertEquals("\"example com\"*", buildFtsQuery("example.com"))
    }

    @Test
    fun `phrase-wrapped decimal mixes with a plain unquoted word`() {
        assertEquals("\"12 50\"* groceries*", buildFtsQuery("12.50 groceries"))
    }

    @Test
    fun `multiple separators phrase-wrap all sub-tokens in order`() {
        assertEquals("\"1 234 56\"*", buildFtsQuery("1.234,56"))
    }

    @Test
    fun `a single resulting sub-token is a plain prefix term, not phrase-wrapped`() {
        assertEquals("foo*", buildFtsQuery("foo."))
    }

    @Test
    fun `cyrillic word with a dot is phrase-wrapped`() {
        assertEquals("\"сайт ру\"*", buildFtsQuery("сайт.ру"))
    }

    @Test
    fun `cyrillic decimal mixes with a plain cyrillic word`() {
        assertEquals("\"1500 50\"* продукты*", buildFtsQuery("1500.50 продукты"))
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

    @Test
    fun `ampersand in unquoted word is replaced with space`() {
        assertEquals("foo* bar*", buildFtsQuery("foo&bar"))
    }

    @Test
    fun `ampersand in quoted phrase is replaced with space`() {
        assertEquals("\"foo bar\"", buildFtsQuery("\"foo&bar\""))
    }

    @Test
    fun `ampersand mixed with other special characters`() {
        assertEquals("foo* bar* baz*", buildFtsQuery("foo&bar:baz"))
    }

    @Test
    fun `multiple ampersands are all replaced`() {
        assertEquals("a* b* c* d*", buildFtsQuery("a&b&c&d"))
    }
}
