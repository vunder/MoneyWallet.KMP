package ru.alexeystarchikov.moneywallet.presentation.dialogs

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.lifecycle.SavedStateHandle
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import ru.alexeystarchikov.moneywallet.extensions.toDouble
import ru.alexeystarchikov.moneywallet.viewModels.AmountViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class AmountSelectDialogContentUITest {

    private fun enterConfirms(key: Key) = runComposeUiTest {
        val viewModel = AmountViewModel(SavedStateHandle()).apply { setup(BigDecimal.ZERO, 2, false) }
        var selected = false
        setContent {
            AmountSelectDialogContent(viewModel = viewModel, onDismiss = {}, onAmountSelected = { selected = true })
        }

        onNodeWithText("7").performClick()
        onNodeWithText("+").performClick()
        onNodeWithText("5").performClick()
        onRoot().performKeyInput { pressKey(key) }
        waitForIdle()

        assertTrue(selected)
        assertEquals(12.0, viewModel.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun enterWithFocusedButton_confirmsInsteadOfPressingButton() = runComposeUiTest {
        val viewModel = AmountViewModel(SavedStateHandle()).apply { setup(BigDecimal.ZERO, 2, false) }
        var selected = false
        setContent {
            AmountSelectDialogContent(viewModel = viewModel, onDismiss = {}, onAmountSelected = { selected = true })
        }

        val five = onNode(hasText("5") and hasClickAction())
        five.performClick()
        five.requestFocus()
        five.performKeyInput { pressKey(Key.Enter) }
        waitForIdle()

        assertTrue(selected)
        assertEquals(5.0, viewModel.getCurrentNumber().toDouble(), 0.0)
    }

    @Test
    fun enterAfterButtonClick_confirmsLikeOk() = enterConfirms(Key.Enter)

    @Test
    fun numPadEnterAfterButtonClick_confirmsLikeOk() = enterConfirms(Key.NumPadEnter)
}
