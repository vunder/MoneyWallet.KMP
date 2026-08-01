package ru.alexeystarchikov.moneywallet.catalogs_screen.tags.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import dev.mokkery.MockMode
import dev.mokkery.answering.returns
import dev.mokkery.every
import dev.mokkery.mock
import kotlinx.coroutines.flow.flowOf
import ru.alexeystarchikov.moneywallet.CrashLogger
import ru.alexeystarchikov.moneywallet.dao.IMoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dao.TagDao
import ru.alexeystarchikov.moneywallet.viewModels.TagsViewModel
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class TagsCatalogScreenUITest {

    @Test
    fun rendersWithoutCrashWhenNoTagsExist() = runComposeUiTest {
        val tagDaoMock = mock<TagDao>(MockMode.autofill) {
            every { allFlow() } returns flowOf(emptyList())
            every { allTagsFlow } returns flowOf(emptyList())
        }
        val dbMock = mock<IMoneyWalletDatabase> {
            every { tagDao } returns tagDaoMock
        }

        val vm = TagsViewModel(database = dbMock, crashLogger = mock<CrashLogger>(MockMode.autofill))

        setContent {
            TagsCatalogScreen(viewModel = vm)
        }
    }
}
