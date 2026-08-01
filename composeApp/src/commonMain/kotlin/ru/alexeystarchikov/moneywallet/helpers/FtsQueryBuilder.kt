package ru.alexeystarchikov.moneywallet.helpers

private val QUOTED_OR_WORD = Regex("\"([^\"]*)\"|(\\S+)")
private val QUOTE_CHARS = Regex("""['"]""")
private val SINGLE_QUOTE = Regex("'")
private val FTS_SPECIAL_CHARS = Regex("""[*^()+\-:{}]""")
private val WHITESPACE = Regex("""\s+""")

/**
 * Sanitizes a user-typed search string into a valid FTS5 MATCH expression.
 *
 * Returns null when the input produces no terms (callers should fall back to the full list).
 * A double-quoted segment becomes an exact FTS5 phrase literal (e.g. "my project" → "my project"),
 * enabling exact-name lookup. Each unquoted whitespace-separated token becomes a prefix query
 * (e.g. "при" → "при*"), enabling incremental search. Both work for Cyrillic and Latin text.
 * An unmatched quote is stripped and its words fall back to prefix tokens.
 */
fun buildFtsQuery(input: String): String? {
    val terms = QUOTED_OR_WORD.findAll(input).flatMap { match ->
        val quotedContent = match.groups[1]?.value
        if (quotedContent != null) toPhraseTerm(quotedContent) else toPrefixTerms(match.groups[2]!!.value)
    }.toList()

    if (terms.isEmpty()) return null
    return terms.joinToString(" ")
}

/** Sanitizes the content of a double-quoted segment into an exact FTS5 phrase literal, or an empty list if it sanitizes to nothing. */
private fun toPhraseTerm(quotedContent: String): List<String> {
    val phrase = quotedContent
        .replace(SINGLE_QUOTE, "")
        .replace(FTS_SPECIAL_CHARS, " ")
        .trim()
        .replace(WHITESPACE, " ")
    return if (phrase.isEmpty()) emptyList() else listOf("\"$phrase\"")
}

/** Sanitizes an unquoted word into one prefix-query term per whitespace-separated piece. */
private fun toPrefixTerms(word: String): List<String> =
    word
        .replace(QUOTE_CHARS, "")
        .replace(FTS_SPECIAL_CHARS, " ")
        .split(WHITESPACE)
        .filter { it.isNotEmpty() }
        .map { "$it*" }
