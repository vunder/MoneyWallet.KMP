package ru.alexeystarchikov.moneywallet.reports.application

import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.matcher.any
import dev.mokkery.mock
import dev.mokkery.verify
import dev.mokkery.verify.VerifyMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import ru.alexeystarchikov.moneywallet.dao.AccountDao
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.CurrencyDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.dao.ReceiverDao
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.dao.repositories.AccountRepository
import ru.alexeystarchikov.moneywallet.dao.repositories.CurrencyRepositoryImpl
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.reports.ReportConfiguration
import ru.alexeystarchikov.moneywallet.reports.domain.ReportClassType
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

class ReportSettingsViewModelUnitTest {
    private lateinit var configMock: ReportConfiguration

    private lateinit var sut: ReportSettingsViewModel

    @BeforeTest
    fun setup() {
        val accountDaoMock = mock<AccountDao> {
            every { all } returns flowOf(emptyList())
        }
        val categoryDaoMock = mock<CategoryDao> {
            every { getStructured() } returns flowOf(emptyList())
        }
        val projectDaoMock = mock<ProjectDao> {
            every { getStructured() } returns flowOf(emptyList())
        }
        val receiverDaoMock = mock<ReceiverDao> {
            every { getStructured() } returns flowOf(emptyList())
        }
        val currencyDaoMock = mock<CurrencyDao> {
            every { observeAll() } returns flowOf(emptyList())
        }
        val tagDaoMock = mock<TagDao> {
            every { allFlow() } returns flowOf(emptyList())
        }
        val databaseMock = mock<IMoneyWalletDatabase> {
            every { accountRepo } returns AccountRepository(accountDaoMock)
            every { accountDao } returns accountDaoMock
            every { categoryDao } returns categoryDaoMock
            every { projectDao } returns projectDaoMock
            every { receiverDao } returns receiverDaoMock
            every { currencyRepo } returns CurrencyRepositoryImpl(currencyDaoMock)
            every { currencyDao } returns currencyDaoMock
            every { tagDao } returns tagDaoMock
        }

        configMock = mock<ReportConfiguration> {
            every { addOnChangeListener(any()) } returns Unit
        }

        val preferenceAccessorMock = mock<TransactionPreferenceAccessor> {
            every { preserveDecimalsFlow } returns flowOf(false)
        }

        sut = ReportSettingsViewModel(databaseMock, preferenceAccessorMock, mock(MockMode.autofill))
    }

    @Test
    fun `splitProjects should get value from splitProjects`() = runTest {
        every { configMock.splitProjects() } returns false
        sut.setConfiguration(ReportClassType.None, configMock, mock())

        sut.splitProjects.first()

        verify(VerifyMode.exactly(1)) { configMock.splitProjects() }
    }

    @Test
    fun `splitReceivers should get value from splitReceivers`() = runTest {
        every { configMock.splitReceivers() } returns true
        sut.setConfiguration(ReportClassType.None, configMock, mock())

        assertTrue(sut.splitReceivers.first())
    }

    @Test
    fun `splitCategories should get value from splitCategories`() = runTest {
        every { configMock.splitCategories() } returns false
        sut.setConfiguration(ReportClassType.None, configMock, mock())

        sut.splitCategories.first()

        verify(VerifyMode.exactly(1)) { configMock.splitCategories() }
    }
}
