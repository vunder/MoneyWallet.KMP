package ru.alexeystarchikov.moneywallet.catalogs_screen.projects.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.ProjectDao
import ru.alexeystarchikov.moneywallet.dao.pojo.ProjectWithLevel
import ru.alexeystarchikov.moneywallet.domain.ApplicationPreferenceAccessor
import ru.alexeystarchikov.moneywallet.domain.TransactionPreferenceAccessor
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import kotlin.test.Test
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class ProjectsCatalogScreenUITest {

    @Test
    fun rendersWithoutCrashWhenNoProjectsExist() = runComposeUiTest {
        val projectDaoMock = mock<ProjectDao>(MockMode.autofill) {
            every { getStructured() } returns flowOf(emptyList<ProjectWithLevel>())
        }
        val dbMock = mock<IMoneyWalletDatabase> {
            every { projectDao } returns projectDaoMock
        }
        val appPrefsMock = mock<ApplicationPreferenceAccessor>(MockMode.autofill) {
            every { lastUsedProjectIdFlow } returns flowOf<Uuid?>(null)
        }
        val txPrefsMock = mock<TransactionPreferenceAccessor>(MockMode.autofill) {
            every { activateProjectSearchFlow } returns flowOf(false)
        }

        val vm = ProjectsViewModel(
            database = dbMock,
            preferenceAccessor = appPrefsMock,
            transactionPreferenceAccessor = txPrefsMock,
            crashLogger = mock<CrashLogger>(MockMode.autofill)
        )

        setContent {
            ProjectsCatalogScreen(viewModel = vm)
        }
    }
}
