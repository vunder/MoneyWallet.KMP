package ru.alexeystarchikov.moneywallet.helpers

private val QUOTED_OR_WORD = Regex("\"([^\"]*)\"|(\\S+)")
private val QUOTE_CHARS = Regex("""['"]""")
private val SINGLE_QUOTE = Regex("'")
private val FTS_SPECIAL_CHARS = Regex("""[*^()+\-:{}&]""")
private val DOT_OR_COMMA = Regex("""[.,]""")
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

/**
 * Sanitizes an unquoted word into prefix-query terms.
 *
 * A word containing a dot or comma is phrase-wrapped instead of turned into independent
 * prefix terms: the `unicode61` tokenizer splits on these characters, so a bareword like
 * "12.50" resolves to more than one token at match time, and FTS5's `*` prefix operator
 * only accepts a bareword resolving to exactly one token — combining them is a query syntax
 * error. Wrapping the sub-tokens as a phrase (with the prefix operator on the phrase itself)
 * is always valid syntax and preserves their order (e.g. "12.50" -> "12 50"*).
 */
private fun toPrefixTerms(word: String): List<String> {
    val sanitized = word
        .replace(QUOTE_CHARS, "")
        .replace(FTS_SPECIAL_CHARS, " ")

    if (!sanitized.contains(DOT_OR_COMMA)) {
        return sanitized
            .split(WHITESPACE)
            .filter { it.isNotEmpty() }
            .map { "$it*" }
    }

    val subTokens = sanitized
        .replace(DOT_OR_COMMA, " ")
        .split(WHITESPACE)
        .filter { it.isNotEmpty() }

    return when (subTokens.size) {
        0 -> emptyList()
        1 -> listOf("${subTokens[0]}*")
        else -> listOf("\"${subTokens.joinToString(" ")}\"*")
    }
}
