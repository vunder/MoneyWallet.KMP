package ru.alexeystarchikov.moneywallet.helpers

/**
 * Sanitizes a user-typed search string into a valid FTS5 MATCH expression.
 *
 * Returns null when the input is blank (callers should fall back to the full list).
 * Each whitespace-separated token becomes a prefix query (e.g. "при" → "при*"),
 * enabling incremental search for Cyrillic and Latin text alike.
 */
fun buildFtsQuery(input: String): String? {
    val tokens = input
        .replace(Regex("""['"]"""), "")
        .replace(Regex("""[*^()+\-:{}]"""), " ")
        .trim()
        .split(Regex("""\s+"""))
        .filter { it.isNotEmpty() }

    if (tokens.isEmpty()) return null
    return tokens.joinToString(" ") { "$it*" }
}
