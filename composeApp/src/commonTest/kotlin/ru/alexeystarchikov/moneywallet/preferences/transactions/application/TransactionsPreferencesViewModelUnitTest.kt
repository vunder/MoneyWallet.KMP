package ru.alexeystarchikov.moneywallet.preferences.transactions.application

import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.everySuspend
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verifySuspend
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.Platform
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionTemplateFields
import ru.alexeystarchikov.moneywallet.preferences.shortcuts.domain.ShortcutsProvider
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

class TransactionsPreferencesViewModelUnitTest {
    private lateinit var preferenceAccessorMock: TransactionPreferenceAccessor
    private lateinit var appPreferenceAccessorMock: ApplicationPreferenceAccessor
    private lateinit var shortcutsProviderMock: ShortcutsProvider
    private lateinit var platformMock: Platform

    private lateinit var sut: TransactionsPreferencesViewModel

    @BeforeTest
    fun setup() {
        preferenceAccessorMock = mock {
            every { preserveDecimalsFlow } returns flowOf()
            every { showTimeFlow } returns flowOf()
            every { dateFormatFlow } returns flowOf()
            every { transactionAutoFillFlow } returns flowOf()
            every { autoFillingFieldsFlow } returns flowOf()
            every { autoCorrectAmountFlow } returns flowOf()
            every { useLocationByDefaultFlow } returns flowOf()
            every { activateReceiverSearchFlow } returns flowOf()
            every { activateCategorySearchFlow } returns flowOf()
            every { activateProjectSearchFlow } returns flowOf()
            every { useContactsFlow } returns flowOf()
            every { generateTransactionNumberFlow } returns flowOf()
            every { fillSplitsFromReceiptFlow } returns flowOf()
            every { fnsLoginFlow } returns flowOf()
            every { fnsPasswordFlow } returns flowOf()
            every { transactionTemplateFieldsFlow } returns flowOf()
            every { groupTransactionsFlow } returns flowOf()
        }
        appPreferenceAccessorMock = mock {
            every { showQrScanIconFlow } returns flowOf()
        }
        shortcutsProviderMock = mock {
            every { installQrCodeScanShortcut() } returns Unit
            every { removeQrCodeScanShortcut() } returns Unit
        }
        platformMock = mock {
            every { isDebug } returns false
        }

        sut = TransactionsPreferencesViewModel(
            preferenceAccessorMock,
            appPreferenceAccessorMock,
            shortcutsProviderMock,
            platformMock
        )
    }

    @Test
    fun `setPreserveDecimals should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setPreserveDecimals(any()) } returns Unit

        listOf(true, false).forEach { value ->
            sut.setPreserveDecimals(value).join()

            verifySuspend { preferenceAccessorMock.setPreserveDecimals(value) }
        }
    }

    @Test
    fun `setShowTime should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setShowTime(any()) } returns Unit

        listOf(true, false).forEach { value ->
            sut.setShowTime(value).join()

            verifySuspend { preferenceAccessorMock.setShowTime(value) }
        }
    }

    @Test
    fun `setDateFormat should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setDateFormat(any()) } returns Unit

        sut.setDateFormat("value").join()

        verifySuspend { preferenceAccessorMock.setDateFormat("value") }
    }

    @Test
    fun `setTransactionAutoFill should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setTransactionAutoFill(any()) } returns Unit

        listOf(true, false).forEach { value ->
            sut.setTransactionAutoFill(value).join()

            verifySuspend { preferenceAccessorMock.setTransactionAutoFill(value) }
        }
    }

    @Test
    fun `setAutoFillingFields should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setAutoFillingFields(any()) } returns Unit

        sut.setAutoFillingFields("value").join()

        verifySuspend { preferenceAccessorMock.setAutoFillingFields("value") }
    }

    @Test
    fun `setAutoCorrectAmount should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setAutoCorrectAmount(any()) } returns Unit
        listOf(true, false).forEach { value ->
            sut.setAutoCorrectAmount(value).join()

            verifySuspend { preferenceAccessorMock.setAutoCorrectAmount(value) }
        }
    }

    @Test
    fun `setUseLocationByDefault should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setUseLocationByDefault(any()) } returns Unit
        listOf(true, false).forEach { value ->
            sut.setUseLocationByDefault(value).join()

            verifySuspend { preferenceAccessorMock.setUseLocationByDefault(value) }
        }
    }

    @Test
    fun `setActivateReceiverSearch should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setActivateReceiverSearch(any()) } returns Unit
        listOf(true, false).forEach { value ->
            sut.setActivateReceiverSearch(value).join()

            verifySuspend { preferenceAccessorMock.setActivateReceiverSearch(value) }
        }
    }

    @Test
    fun `setActivateCategorySearch should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setActivateCategorySearch(any()) } returns Unit
        listOf(true, false).forEach { value ->
            sut.setActivateCategorySearch(value).join()

            verifySuspend { preferenceAccessorMock.setActivateCategorySearch(value) }
        }
    }

    @Test
    fun `setActivateProjectSearch should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setActivateProjectSearch(any()) } returns Unit
        listOf(true, false).forEach { value ->
            sut.setActivateProjectSearch(value).join()

            verifySuspend { preferenceAccessorMock.setActivateProjectSearch(value) }
        }
    }

    @Test
    fun `setUseContacts should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setUseContacts(any()) } returns Unit
        listOf(true, false).forEach { value ->
            sut.setUseContacts(value).join()

            verifySuspend { preferenceAccessorMock.setUseContacts(value) }
        }
    }

    @Test
    fun `setGenerateTransactionNumber should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setGenerateTransactionNumber(any()) } returns Unit
        listOf(true, false).forEach { value ->
            sut.setGenerateTransactionNumber(value).join()

            verifySuspend { preferenceAccessorMock.setGenerateTransactionNumber(value) }
        }
    }

    @Test
    fun `setShowQrScanIcon should set accessor's value`() = runTest {
        everySuspend { appPreferenceAccessorMock.setShowQrScanIcon(any()) } returns Unit
        listOf(true, false).forEach { value ->
            sut.setShowQrScanIcon(value).join()

            verifySuspend { appPreferenceAccessorMock.setShowQrScanIcon(value) }
        }
    }

    @Test
    fun `setFillSplitsFromReceipt should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setFillSplitsFromReceipt(any()) } returns Unit
        listOf(true, false).forEach { value ->
            sut.setFillSplitsFromReceipt(value).join()

            verifySuspend { preferenceAccessorMock.setFillSplitsFromReceipt(value) }
        }
    }

    @Test
    fun `setFnsLogin should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setFnsLogin(any()) } returns Unit

        sut.setFnsLogin("value").join()

        verifySuspend { preferenceAccessorMock.setFnsLogin("value") }
    }

    @Test
    fun `setFnsPassword should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setFnsPassword(any()) } returns Unit

        sut.setFnsPassword("value").join()

        verifySuspend { preferenceAccessorMock.setFnsPassword("value") }
    }

    @Test
    fun `setTransactionTemplateFields should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setTransactionTemplateFields(any()) } returns Unit
        val value = TransactionTemplateFields(42)
        sut.setTransactionTemplateFields(value).join()

        verifySuspend { preferenceAccessorMock.setTransactionTemplateFields(value) }
    }

    @Test
    fun `setGroupTransactions should set accessor's value`() = runTest {
        everySuspend { preferenceAccessorMock.setGroupTransactions(any()) } returns Unit
        listOf(true, false).forEach { value ->
            sut.setGroupTransactions(value).join()

            verifySuspend { preferenceAccessorMock.setGroupTransactions(value) }
        }
    }

    @Test
    fun `installQrCodeScanShortcut should call provider`() {
        sut.installQrCodeScanShortcut()

        verify { shortcutsProviderMock.installQrCodeScanShortcut() }
    }

    @Test
    fun `removeQrCodeScanShortcut should call provider`() {
        sut.removeQrCodeScanShortcut()

        verify { shortcutsProviderMock.removeQrCodeScanShortcut() }
    }

    @Test
    fun `hasQrScanFeature should be true when prefs is russian and country is Russia`() {
        every { appPreferenceAccessorMock.isRussian } returns true
        every { platformMock.country } returns "Russia"

        assertTrue(sut.hasQrScanFeature)
    }

    @Test
    fun `hasQrScanFeature should be true when prefs is russian and country is russia`() {
        every { appPreferenceAccessorMock.isRussian } returns true
        every { platformMock.country } returns "russia"

        assertTrue(sut.hasQrScanFeature)
    }

    @Test
    fun `hasQrScanFeature should be true when prefs is not russian and country is Russia but DEBUG`() {
        every { appPreferenceAccessorMock.isRussian } returns false
        every { platformMock.country } returns "Russia"
        every { platformMock.isDebug } returns true

        assertTrue(sut.hasQrScanFeature)
    }

    @Test
    fun `hasQrScanFeature should be true when prefs is russian and country is not Russia bug DEBUG`() {
        every { appPreferenceAccessorMock.isRussian } returns true
        every { platformMock.country } returns "Foo"
        every { platformMock.isDebug } returns true

        assertTrue(sut.hasQrScanFeature)
    }
}