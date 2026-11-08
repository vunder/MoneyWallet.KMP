package ru.alexeystarchikov.moneywallet.appAbout

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.matcher.capture.capture
import dev.mokkery.matcher.capture.get
import dev.mokkery.matcher.capture.Capture.Companion.slot
import dev.mokkery.verify
import ru.alexeystarchikov.moneywallet.BuildKonfig
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.dao.DB_VERSION
import ru.alexeystarchikov.moneywallet.domain.AppServices
import ru.alexeystarchikov.moneywallet.getCurrentStore
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AppAboutViewModelUnitTest {
    private val appServicesMock = mock<AppServices>()
    private val platformMock = mock<Platform>()
    private lateinit var sut: AppAboutViewModel

    @BeforeTest
    fun setup() {
        every { appServicesMock.openUrl(any()) } returns Unit
        every { appServicesMock.launchEmail(any(), any(), any()) } returns Unit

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

    @Test
    fun openUserGuide_russianUppercase_opensRussianGuide() {
        every { platformMock.language } returns "RU"

        sut.openUserGuide()

        verify { appServicesMock.openUrl("https://money-wallet.net/ru/help/") }
    }

    @Test
    fun openVkPage_opensVkUrl() {
        sut.openVkPage()

        verify { appServicesMock.openUrl("http://vk.com/MoneyWallet") }
    }

    @Test
    fun sendIconAuthorEmail_emailsIconAuthor() {
        sut.sendIconAuthorEmail()

        verify { appServicesMock.launchEmail("spider3220@outlook.com", "", "") }
    }

    @Test
    fun sendEmail_sendsSupportRequestWithDeviceInfo() {
        every { platformMock.name } returns "TestOS 1"
        every { platformMock.deviceName } returns "Pixel X"
        every { platformMock.platform } returns "android"
        every { platformMock.country } returns "CZ"
        every { platformMock.language } returns "cs"
        val subject = slot<String>()
        val body = slot<String>()
        every { appServicesMock.launchEmail(any(), capture(subject), capture(body)) } returns Unit

        sut.sendEmail()

        verify { appServicesMock.launchEmail("support@money-wallet.net", any(), any()) }
        assertEquals("#MoneyWallet ${BuildKonfig.VERSION_NAME} support request", subject.get())
        listOf(
            "App ${BuildKonfig.VERSION_NAME} Code ${BuildKonfig.VERSION_CODE}",
            "TestOS 1", "Pixel X", "Platform android", "Flavor=${getCurrentStore()}",
            "DB_VERSION=$DB_VERSION", "Country=CZ", "Language=cs"
        ).forEach { assertTrue(it in body.get(), "missing '$it' in:\n${body.get()}") }
    }
}
