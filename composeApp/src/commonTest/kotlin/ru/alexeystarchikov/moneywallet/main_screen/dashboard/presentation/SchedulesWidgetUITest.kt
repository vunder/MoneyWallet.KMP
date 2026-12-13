package ru.alexeystarchikov.moneywallet.main_screen.dashboard.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.v2.runComposeUiTest
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextDaysRow
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextSevenDaysUiState
import ru.alexeystarchikov.moneywallet.persistentListOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

@OptIn(ExperimentalTestApi::class)
class SchedulesWidgetUITest {
    @Test
    fun `overdue group shows missed count and sum and only nearest rows open the menu`() =
        runComposeUiTest {
            val nearest = ScheduleUiModel.EMPTY.copy(id = Uuid.random())
            val later = ScheduleUiModel.EMPTY.copy(id = Uuid.random())
            val overdue = ScheduleUiModel.EMPTY.copy(id = Uuid.random())
            val longClicked = mutableListOf<Uuid>()
            setContent {
                SchedulesWidget(
                    nextDays = NextSevenDaysUiState(
                        overdue = persistentListOf(
                            NextDaysRow(
                                overdue,
                                isNearest = true,
                                missed = 3
                            )
                        ),
                        upcoming = persistentListOf(
                            NextDaysRow(nearest, isNearest = true),
                            NextDaysRow(later, isNearest = false)
                        ),
                        overdueTotalText = "-300",
                        totalText = "-200"
                    ),
                    onClick = {},
                    onLongClick = { longClicked.add(it.id) }
                )
            }
            onNodeWithTag("dashboard-overdue-total").assertIsDisplayed()
            onAllNodesWithTag("dashboard-missed", useUnmergedTree = true).assertCountEquals(1)
            onAllNodesWithTag("dashboard-next-days-row").assertCountEquals(2)
            onNodeWithTag("dashboard-next-days-row-readonly").performTouchInput { longClick() }
            assertEquals(emptyList(), longClicked)
        }
}
