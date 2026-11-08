package ru.alexeystarchikov.moneywallet.appAbout

import kotlin.test.Test
import kotlin.test.assertEquals

class UserGuideUrlTest {
    @Test
    fun russianOpensRussianGuide() =
        assertEquals("https://money-wallet.net/ru/help/", userGuideUrl("ru"))

    @Test
    fun everythingElseOpensEnglishGuide() {
        for (language in listOf("en", "cs", "de", ""))
            assertEquals("https://money-wallet.net/en/help/", userGuideUrl(language))
    }
}
