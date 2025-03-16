package ru.alexeystarchikov.moneywallet.preferences.shortcuts.application

import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.application.CategorySelectViewModel
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabaseInternal
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.uuid.Uuid

class CategorySelectViewModelUnitTest {
    private lateinit var applicationPrefsAccessorMock: ApplicationPreferenceAccessor
    private lateinit var transactionPrefsAccessorMock: TransactionPreferenceAccessor
    private lateinit var sut: CategorySelectViewModel

    @BeforeTest
    fun setup() {
        applicationPrefsAccessorMock = mockk(relaxed = true)
        transactionPrefsAccessorMock = mockk(relaxed = true)

        val dbMock = mockk<MoneyWalletDatabaseInternal>(relaxed = true) {
        }
        val databaseMock = MoneyWalletDatabase(dbMock)

        sut = CategorySelectViewModel(
            databaseMock,
            applicationPrefsAccessorMock,
            transactionPrefsAccessorMock
        )
    }

    @Test
    fun `setLastUsedCategoryId should set category in preferences`() = runTest {
        val id = Uuid.random()

        sut.setLastUsedCategoryId(id)

        coVerify { applicationPrefsAccessorMock.setLastUsedCategoryId(id) }
        coVerify(exactly = 0) { applicationPrefsAccessorMock.setLastUsedAccountId(id) }
    }

    @Test
    fun `setLastUsedTransferAccountId should set category in preferences`() = runTest {
        val id = Uuid.random()

        sut.setLastUsedTransferAccountId(id)

        coVerify { applicationPrefsAccessorMock.setLastUsedTransferAccountId(id) }
        coVerify(exactly = 0) { applicationPrefsAccessorMock.setLastUsedCategoryId(id) }
    }
}