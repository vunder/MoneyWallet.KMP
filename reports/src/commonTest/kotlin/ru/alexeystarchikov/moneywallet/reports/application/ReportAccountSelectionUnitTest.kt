package ru.alexeystarchikov.moneywallet.reports.application

import ru.alexeystarchikov.moneywallet.models.Account
import ru.alexeystarchikov.moneywallet.reports.models.ReportSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.uuid.Uuid

class ReportAccountSelectionUnitTest {
    private val _closed = account("Closed", isOpen = false)
    private val _cash = account("Cash")
    private val _card = account("Card")
    private val _savings = account("Savings")
    private val _deposit = account("Deposit")
    private val _accounts = listOf(_closed, _cash, _card, _savings, _deposit)

    @Test
    fun `should select first three open accounts by default for several accounts`() {
        assertEquals(
            listOf(_cash.id, _card.id, _savings.id),
            getReportAccountSelection(null, _accounts, ReportSettings.SeveralAccounts)
        )
    }

    @Test
    fun `should select all accounts including closed by default for accounts`() {
        assertEquals(
            listOf(_closed.id, _cash.id, _card.id, _savings.id, _deposit.id),
            getReportAccountSelection(null, _accounts, ReportSettings.Accounts)
        )
    }

    @Test
    fun `should prefer saved selection for several accounts`() {
        assertEquals(
            listOf(_deposit.id, _closed.id),
            getReportAccountSelection(listOf(_deposit.id, _closed.id), _accounts, ReportSettings.SeveralAccounts)
        )
    }

    @Test
    fun `should prefer saved selection for accounts`() {
        assertEquals(
            listOf(_deposit.id, _closed.id),
            getReportAccountSelection(listOf(_deposit.id, _closed.id), _accounts, ReportSettings.Accounts)
        )
    }

    @Test
    fun `should select nothing for several accounts when there are no open accounts`() {
        assertEquals(
            emptyList(),
            getReportAccountSelection(null, listOf(_closed), ReportSettings.SeveralAccounts)
        )
    }

    @Test
    fun `should save all accounts as explicit list for several accounts`() {
        assertEquals(
            _accounts.map { it.id },
            getReportAccountsToSave(null, _accounts, ReportSettings.SeveralAccounts)
        )
    }

    @Test
    fun `should save all accounts as null for accounts`() {
        assertNull(getReportAccountsToSave(null, _accounts, ReportSettings.Accounts))
    }

    @Test
    fun `should save partial selection as is`() {
        assertEquals(
            listOf(_card.id),
            getReportAccountsToSave(listOf(_card.id), _accounts, ReportSettings.SeveralAccounts)
        )
    }

    private fun account(name: String, isOpen: Boolean = true) =
        Account(id = Uuid.random(), name = name, isOpen = isOpen)
}
