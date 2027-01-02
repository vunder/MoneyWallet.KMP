package ru.alexeystarchikov.moneywallet.main_screen.schedule.presentation

import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import moneywallet.composeapp.generated.resources.Res
import moneywallet.composeapp.generated.resources.budget_delete
import moneywallet.composeapp.generated.resources.budget_edit
import moneywallet.composeapp.generated.resources.calendar_planned_open
import moneywallet.composeapp.generated.resources.dashboard_missed_times
import moneywallet.composeapp.generated.resources.dialog_ok
import moneywallet.composeapp.generated.resources.notifications_schedule_reminder_tomorrow
import moneywallet.composeapp.generated.resources.recurring_no_items
import moneywallet.composeapp.generated.resources.schedule_days_late
import moneywallet.composeapp.generated.resources.schedule_edit_and_execute
import moneywallet.composeapp.generated.resources.schedule_every_n_weeks
import moneywallet.composeapp.generated.resources.schedule_execute
import moneywallet.composeapp.generated.resources.schedule_execute_title
import moneywallet.composeapp.generated.resources.schedule_postpone
import moneywallet.composeapp.generated.resources.schedule_postpone_custom
import moneywallet.composeapp.generated.resources.schedule_postpone_wrong_date_title
import moneywallet.composeapp.generated.resources.schedule_repeat
import moneywallet.composeapp.generated.resources.schedule_rule_weekday_last
import moneywallet.composeapp.generated.resources.schedule_show_history
import moneywallet.composeapp.generated.resources.schedule_skip
import moneywallet.composeapp.generated.resources.transaction_duplicate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.domain.Amount
import ru.alexeystarchikov.moneywallet.domain.ScheduleUiModel
import ru.alexeystarchikov.moneywallet.domain.TransactionDate
import ru.alexeystarchikov.moneywallet.main_screen.dashboard.domain.NextDaysRow
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleGroup
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleSummary
import ru.alexeystarchikov.moneywallet.main_screen.schedule.domain.ScheduleTabUiState
import ru.alexeystarchikov.moneywallet.models.ScheduleType
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.AppTheme
import ru.alexeystarchikov.moneywallet.presentation.ui.theme.customColors
import ru.alexeystarchikov.moneywallet.toImmutableList

@OptIn(ExperimentalTestApi::class)
class ScheduleContentUITest {
    // Tuesday
    private val today = LocalDate(2026, 12, 15)
    private val calls = mutableListOf<String>()
    private var texts = emptyMap<StringResource, String>()
    private var twoWeeksLate = ""
    private var missedTwice = ""

    private fun row(
        day: Int,
        name: String,
        isNearest: Boolean = true,
        missed: Int = 0,
        change: ScheduleUiModel.() -> ScheduleUiModel = { this }
    ) = NextDaysRow(
        model = ScheduleUiModel(
            id = Uuid.random(),
            date = TransactionDate(null, "$day.12", "", LocalDateTime(2026, 12, day, 0, 0)),
            amount = Amount.ExpenseAmount("-$5$day", BigDecimal.ZERO),
            categoryName = name,
            accountName = "Checking",
            type = ScheduleType.EveryWeek
        ).change(),
        isNearest = isNearest,
        missed = missed
    )

    private fun ComposeUiTest.setSchedules(vararg groups: ScheduleGroup, needAsk: Boolean = false) {
        setContent {
            texts = listOf(
                Res.string.schedule_execute, Res.string.schedule_postpone, Res.string.schedule_skip,
                Res.string.schedule_edit_and_execute, Res.string.budget_edit, Res.string.budget_delete,
                Res.string.transaction_duplicate, Res.string.schedule_show_history, Res.string.schedule_repeat,
                Res.string.schedule_execute_title, Res.string.schedule_postpone_custom, Res.string.dialog_ok,
                Res.string.schedule_postpone_wrong_date_title, Res.string.recurring_no_items,
                Res.string.calendar_planned_open, Res.string.notifications_schedule_reminder_tomorrow
            ).associateWith { stringResource(it) }
            twoWeeksLate = pluralStringResource(Res.plurals.schedule_days_late, 14, 14)
            missedTwice = stringResource(Res.string.dashboard_missed_times, 2)
            AppTheme {
                ScheduleContent(
                    state = ScheduleTabUiState(
                        today = today,
                        summary = ScheduleSummary("-$1,593", "$800", "$2,393"),
                        groups = groups.toList().toImmutableList()
                    ),
                    onEditSchedule = { calls += "edit" },
                    onEditAndExecuteSchedule = { calls += "editAndExecute" },
                    onDuplicateSchedule = { calls += "duplicate" },
                    onScheduleHistory = { calls += "history" },
                    needAskScheduleExecution = { needAsk },
                    executeSchedule = { calls += "execute" },
                    getNextPayDate = { _, _ -> "" },
                    skipSchedule = { _, _ -> calls += "skip" },
                    postponeSchedule = { _, _ -> calls += "postpone" },
                    deleteSchedule = { calls += "delete" },
                    onOpenCalendar = { calls += "calendar" }
                )
            }
        }
        waitForIdle()
    }

    private fun week(vararg rows: NextDaysRow) =
        ScheduleGroup.ThisWeekGroup("-$42", rows.toList().toImmutableList())

    private fun overdue(vararg rows: NextDaysRow) =
        ScheduleGroup.ExpiredGroup("-$42", rows.toList().toImmutableList())

    private fun text(resource: StringResource) = texts.getValue(resource)

    private fun inSheet() = hasAnyAncestor(hasTestTag("schedule-sheet"))

    @Test
    fun showsSummaryAndGroupTotals() = runComposeUiTest {
        setSchedules(week(row(17, "Groceries")))

        listOf("-$1,593", "$800", "$2,393", "-$42").forEach { onNodeWithText(it, substring = true).assertIsDisplayed() }
    }

    private fun ComposeUiTest.tileColor(name: String) =
        onNodeWithText(name, substring = true).fetchSemanticsNode().config[DateTileColorKey]

    @Test
    fun dateTileColorShowsHowSoonThePaymentIs() = runComposeUiTest {
        setSchedules(
            overdue(row(14, "Utilities")),
            week(row(15, "Groceries"), row(16, "Streaming"), row(17, "Phone"), row(18, "Gym"))
        )

        assertEquals(customColors.scheduleOverdueColor, tileColor("Utilities"))
        assertEquals(customColors.scheduleTodayColor, tileColor("Groceries"))
        assertEquals(customColors.scheduleSoonColor, tileColor("Streaming"))
        assertEquals(customColors.scheduleSoonColor, tileColor("Phone"))
        val later = tileColor("Gym")
        assertTrue(later !in listOf(customColors.scheduleOverdueColor, customColors.scheduleTodayColor, customColors.scheduleSoonColor))
    }

    @Test
    fun repeatsHaveTheSameDateTileColors() = runComposeUiTest {
        setSchedules(week(row(16, "Streaming", isNearest = false), row(18, "Gym", isNearest = false)))

        assertEquals(customColors.scheduleSoonColor, tileColor("Streaming"))
        assertTrue(tileColor("Gym") != customColors.scheduleSoonColor)
    }

    @Test
    fun dateTileOfTomorrowSaysSo() = runComposeUiTest {
        setSchedules(week(row(16, "Streaming"), row(17, "Phone")))

        onAllNodesWithText(text(Res.string.notifications_schedule_reminder_tomorrow), substring = true)
            .assertCountEquals(1)
    }

    @Test
    fun rowShowsAccountProjectMemoAndTags() = runComposeUiTest {
        setSchedules(week(row(17, "Groceries") {
            copy(receiverName = "Shop", projectName = "Home", memo = "Weekly shop", tags = listOf("food"))
        }))

        listOf("Shop · Checking", "Home · Weekly shop", "food").forEach {
            onNodeWithText(it, substring = true).assertIsDisplayed()
        }
    }

    @Test
    fun transferRowShowsAccountsFromSourceToDestination() = runComposeUiTest {
        setSchedules(
            week(
                row(17, "") { copy(amount = Amount.TransferAmount("$1", BigDecimal.ZERO, false), otherAccountName = "Savings") },
                row(18, "") { copy(amount = Amount.TransferAmount("$2", BigDecimal.ZERO, true), otherAccountName = "Card") }
            )
        )

        onNodeWithText("Checking → Savings", substring = true).assertIsDisplayed()
        onNodeWithText("Card → Checking", substring = true).assertIsDisplayed()
    }

    @Test
    fun clickAndLongClickOpenTheSheetInsteadOfTheEditor() = runComposeUiTest {
        setSchedules(week(row(17, "Groceries")))

        onNodeWithText("Groceries", substring = true).performClick()
        onNode(inSheet() and hasText(text(Res.string.schedule_show_history), substring = true)).performClick()
        onNodeWithText("Groceries", substring = true).performTouchInput { longClick() }
        onNode(inSheet() and hasText(text(Res.string.schedule_skip))).assertIsDisplayed()

        assertEquals(listOf("history"), calls)
    }

    @Test
    fun sheetRunsEveryAction() = runComposeUiTest {
        setSchedules(week(row(17, "Groceries")))

        mapOf(
            Res.string.schedule_execute to "execute",
            Res.string.schedule_edit_and_execute to "editAndExecute",
            Res.string.budget_edit to "edit",
            Res.string.transaction_duplicate to "duplicate",
            Res.string.schedule_show_history to "history"
        ).forEach { (button, call) ->
            calls.clear()
            onNodeWithText("Groceries", substring = true).performClick()
            onNode(inSheet() and hasText(text(button))).performScrollTo().performClick()
            waitForIdle()
            assertEquals(listOf(call), calls)
        }
    }

    @Test
    fun repeatIsAnnouncedAndItsSheetHasOnlyEdit() = runComposeUiTest {
        setSchedules(week(row(17, "Groceries", isNearest = false)))

        onNode(hasStateDescription(text(Res.string.schedule_repeat))).performClick()

        listOf(
            Res.string.schedule_execute, Res.string.schedule_postpone, Res.string.schedule_skip,
            Res.string.schedule_edit_and_execute, Res.string.transaction_duplicate,
            Res.string.schedule_show_history, Res.string.budget_delete
        ).forEach { onNodeWithText(text(it)).assertDoesNotExist() }
        onNode(inSheet() and hasText(text(Res.string.budget_edit))).performClick()
        assertEquals(listOf("edit"), calls)
    }

    @Test
    fun overdueRowShowsHowLateItIsAndExecutesAfterTheConfirmation() = runComposeUiTest {
        setSchedules(overdue(row(1, "Utilities", missed = 2)), needAsk = true)
        onNodeWithText("$twoWeeksLate · $missedTwice", substring = true).assertIsDisplayed()

        onNodeWithText(text(Res.string.schedule_execute)).performClick()

        assertTrue(calls.isEmpty())
        onNodeWithText(text(Res.string.schedule_execute_title)).assertIsDisplayed()
        onNode(hasText(text(Res.string.schedule_execute)) and hasAnyAncestor(isDialog())).performClick()
        assertEquals(listOf("execute"), calls)
    }

    @Test
    fun postponingToTheSameDateShowsAnError() = runComposeUiTest {
        setSchedules(overdue(row(13, "Utilities")))

        onNodeWithText(text(Res.string.schedule_postpone)).performClick()
        onNodeWithText(text(Res.string.schedule_postpone_custom)).performClick()
        onNodeWithText(text(Res.string.dialog_ok)).performClick()

        onNodeWithText(text(Res.string.schedule_postpone_wrong_date_title)).assertIsDisplayed()
        onNodeWithText(text(Res.string.dialog_ok)).performClick()
        onNodeWithText(text(Res.string.schedule_postpone_wrong_date_title)).assertDoesNotExist()
        assertTrue(calls.isEmpty())
    }

    @Test
    fun opensTheCalendar() = runComposeUiTest {
        setSchedules(week(row(17, "Groceries")))

        onNodeWithContentDescription(text(Res.string.calendar_planned_open)).performClick()

        assertEquals(listOf("calendar"), calls)
    }

    @Test
    fun opensTheCalendarWithoutSchedules() = runComposeUiTest {
        setSchedules()

        onNodeWithContentDescription(text(Res.string.calendar_planned_open)).performClick()

        assertEquals(listOf("calendar"), calls)
    }

    @Test
    fun showsEmptyState() = runComposeUiTest {
        setSchedules()

        onNodeWithText(text(Res.string.recurring_no_items)).assertIsDisplayed()
    }

    @Test
    fun repeatRulesAreReadable() = runComposeUiTest {
        val names = currentPlatform.getShortWeekNames()
        var rules = emptyList<String>()
        var everyTwoWeeks = ""
        var lastSunday = ""
        setContent {
            fun model(type: ScheduleType, period: Int?) = ScheduleUiModel(type = type, repeatPeriod = period)
            everyTwoWeeks = pluralStringResource(Res.plurals.schedule_every_n_weeks, 2, 2)
            lastSunday = stringResource(Res.string.schedule_rule_weekday_last, names[6])
            rules = listOf(
                model(ScheduleType.EveryNWeeks, 2).repeatRule(),
                // Monday and Sunday
                model(ScheduleType.EveryDaysOfWeek, 0b11).repeatRule(),
                model(ScheduleType.EverySomeDayOfWeekOfMonth, 4 shl 8).repeatRule()
            )
        }
        waitForIdle()

        assertEquals(listOf(everyTwoWeeks, "${names[0]}, ${names[6]}", lastSunday), rules)
    }

    @Test
    fun postponedPaymentAndARepeatCanBeOnTheSameDay() = runComposeUiTest {
        val nearest = row(16, "Groceries")
        setSchedules(week(nearest, nearest.copy(isNearest = false)))

        onAllNodesWithText("Groceries", substring = true).assertCountEquals(2)
    }

    @Test
    fun missedRepeatOfAPostponedPaymentCannotBeExecuted() = runComposeUiTest {
        setSchedules(overdue(row(10, "Groceries", isNearest = false)))

        onNodeWithText("Groceries", substring = true).assertIsDisplayed()
        onNodeWithText(text(Res.string.schedule_execute)).assertDoesNotExist()
    }
}
