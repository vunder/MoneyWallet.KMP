package ru.alexeystarchikov.moneywallet.appAbout

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.domain.AppServices
import kotlin.test.BeforeTest
import kotlin.test.Test

class AppAboutViewModelUnitTest {
    private val appServicesMock = mock<AppServices>()
    private val platformMock = mock<Platform>()
    private lateinit var sut: AppAboutViewModel

    @BeforeTest
    fun setup() {
        every { appServicesMock.openUrl(any()) } returns Unit

        sut = AppAboutViewModel(appServicesMock, platformMock)
    }

    @Test
    fun openUserGuide_russian_opensRussianGuide() {
        every { platformMock.language } returns "ru"

        sut.openUserGuide()

        verify { appServicesMock.openUrl("https://money-wallet.net/ru/help/") }
    }

    @Test
    fun openUserGuide_otherLanguages_openEnglishGuide() {
        for (language in listOf("en", "cs", "de", "foo")) {
            every { platformMock.language } returns language

            sut.openUserGuide()

            verify { appServicesMock.openUrl("https://money-wallet.net/en/help/") }
        }
    }
}
