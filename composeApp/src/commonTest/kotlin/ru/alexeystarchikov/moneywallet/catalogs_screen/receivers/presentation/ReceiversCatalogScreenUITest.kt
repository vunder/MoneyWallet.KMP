package ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.catalogs_screen.receivers.application.ReceiverHierarchyService
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ReceiverDao
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.LocationObserver
import ru.alexeystarchikov.moneywallet.viewModels.ReceiversViewModel
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ReceiversCatalogScreenUITest {

    @Test
    fun rendersWithoutCrashWhenNoReceiversExist() = runComposeUiTest {
        val receiverDaoMock = mock<ReceiverDao>(MockMode.autofill) {
            every { getStructured() } returns flowOf(emptyList())
        }
        val dbMock = mock<IMoneyWalletDatabase> {
            every { receiverDao } returns receiverDaoMock
        }
        val txPrefsMock = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
            every { activateReceiverSearchFlow } returns flowOf(false)
        }
        val locationObserverMock = mock<LocationObserver>(MockMode.autofill)

        val vm = ReceiversViewModel(
            database = dbMock,
            hierarchyService = ReceiverHierarchyService(dbMock),
            preferenceAccessor = txPrefsMock,
            locationObserver = locationObserverMock,
            crashLogger = mock<CrashLogger>(MockMode.autofill)
        )

        setContent {
            ReceiversCatalogScreen(viewModel = vm)
        }
    }
}
