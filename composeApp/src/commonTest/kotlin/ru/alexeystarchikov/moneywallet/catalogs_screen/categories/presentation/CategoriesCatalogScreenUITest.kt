package ru.alexeystarchikov.moneywallet.catalogs_screen.categories.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.CategoryDao
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.domain.CategoryUiModelFactory
import ru.alexeystarchikov.moneywallet.viewModels.CategoriesViewModel
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class CategoriesCatalogScreenUITest {

    @Test
    fun rendersWithoutCrashWhenNoCategoriesExist() = runComposeUiTest {
        val categoryDaoMock = mock<CategoryDao>(MockMode.autofill) {
            every { getStructured() } returns flowOf(emptyList<CategoryWithLevel>())
        }
        val dbMock = mock<IMoneyWalletDatabase> {
            every { categoryDao } returns categoryDaoMock
        }
        val modelFactoryMock = mock<CategoryUiModelFactory>(MockMode.autofill)

        val vm = CategoriesViewModel(
            database = dbMock,
            modelFactory = modelFactoryMock,
            crashLogger = mock<CrashLogger>(MockMode.autofill)
        )

        setContent {
            CategoriesCatalogScreen(viewModel = vm)
        }
    }
}
