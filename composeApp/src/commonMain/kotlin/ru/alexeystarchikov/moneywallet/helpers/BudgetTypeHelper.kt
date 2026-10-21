package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.atTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import ru.alexeystarchikov.moneywallet.currentPlatform
import ru.alexeystarchikov.moneywallet.models.Budget
import ru.alexeystarchikov.moneywallet.models.BudgetType
import kotlin.math.max
import kotlin.math.min


class BudgetTypeHelper {
    private var mBudgetType: BudgetType
    private var mStart: Int? = null
    private var mEnd: Int? = null
    var dateStart: LocalDateTime = currentLocalDateTime()
        private set
    var dateEnd: LocalDateTime = currentLocalDateTime()
        private set
    private var mLocale: String

    constructor(
        budgetType: BudgetType,
        start: Int?,
        end: Int?,
        date: LocalDateTime = currentLocalDateTime()
    ) : this(budgetType, start, end, date, "")

    /** Period of [budget] containing [date]; [BudgetType.OneTime] budgets always have their own fixed period */
    constructor(budget: Budget, date: LocalDateTime = currentLocalDateTime()) :
            this(budget.type, budget.startDate, budget.endDate, date) {
        if (budget.type == BudgetType.OneTime) {
            dateStart = budget.periodStart ?: dateStart
            dateEnd = budget.periodEnd ?: dateEnd
        }
    }

    internal constructor(budgetType: BudgetType, date: LocalDateTime, locale: String) {
        mBudgetType = budgetType
        mLocale = locale
        defaultRange(date)
        calculateDateRange(date)
    }

    internal constructor(
        budgetType: BudgetType,
        start: Int?,
        end: Int?,
        date: LocalDateTime,
        locale: String
    ) {
        mBudgetType = budgetType
        if (start == null || end == null) {
            defaultRange(date)
        } else {
            mStart = start
            mEnd = end
        }
        mLocale = locale
        calculateDateRange(date)
    }

    private fun defaultRange(date: LocalDateTime) {
        mStart = 1
        when {
            mBudgetType === BudgetType.Weekly -> {
                mEnd = 7
            }

            mBudgetType === BudgetType.Monthly -> {
                mEnd = date.daysInMonth()
            }

            mBudgetType === BudgetType.Yearly -> {
                mEnd = 12
            }
        }
    }

    private fun calculateDateRange(date: LocalDateTime) {
        dateStart = date
        dateEnd = dateStart
        if (mBudgetType === BudgetType.Weekly) {
            mStart = min(7, max(1, mStart!!))
            mEnd = min(7, max(1, mEnd!!))
            //Calculating first day of week: shifting back current day to a day of week, when shifting forward to a first day of week
            val fdow =
                if (mLocale.isBlank())
                    currentPlatform.firstDayOfWeek
                else
                    currentPlatform.getFirstDayOfWeek(mLocale)
            val dow = date.dayOfWeek.isoDayNumber
            val someDate = date.date.plus(-dow + fdow, DateTimeUnit.DAY)
//            if (fdow != 7 && dow == 7) {
//                someDate = someDate.minus(1, DateTimeUnit.WEEK)
//            }
            setDateEnd(someDate.plus(mEnd!!, DateTimeUnit.DAY))
            if (mEnd!! > mStart!!) {
                setDateStart(someDate.plus(mStart!! - 1, DateTimeUnit.DAY))
            } else {
                if (dow > mEnd!!) {
                    setDateStart(someDate.plus(mStart!! - 1, DateTimeUnit.DAY))
                    setDateEnd(
                        dateEnd.date
                            .plus(1, DateTimeUnit.WEEK)
                    )
                } else {
                    setDateStart(
                        someDate
                            .plus(-dow, DateTimeUnit.DAY)
                            .plus(-(7 - mStart!!), DateTimeUnit.DAY)
                    )
                }
            }
        } else if (mBudgetType === BudgetType.Monthly) {
            var daysInMonth = date.daysInMonth()
            if (mEnd!! > mStart!!) {
                var day = min(max(1, min(daysInMonth, max(1, mEnd!!))), daysInMonth)
                setDateEnd(
                    LocalDate(date.year, date.month, day).plus(1, DateTimeUnit.DAY)
                )
                day = min(daysInMonth, max(1, mStart!!))
                setDateStart(LocalDate(date.year, date.month, day))
            } else {
                if (date.day > mEnd!!) {
                    var day = min(max(1, min(daysInMonth, max(1, mStart!!))), daysInMonth)
                    setDateStart(LocalDate(date.year, date.month, day))
                    val nextMonthAfterStartDate = dateEnd.date.plus(1, DateTimeUnit.MONTH)
                    daysInMonth =
                        nextMonthAfterStartDate.daysInMonth()// calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                    day = min(daysInMonth, max(1, mEnd!!))
                    setDateEnd(
                        LocalDate(
                            nextMonthAfterStartDate.year,
                            nextMonthAfterStartDate.month,
                            day
                        )
                    )
                } else {
                    var day = min(daysInMonth, max(1, mEnd!!))
                    setDateEnd(LocalDate(date.year, date.month, day))
                    val nextDayAfterEndDate = dateEnd.date.plus(1, DateTimeUnit.DAY)
                    val previousMonth = nextDayAfterEndDate.minus(1, DateTimeUnit.MONTH)
                    daysInMonth = previousMonth.daysInMonth()
                    day = min(daysInMonth, max(1, mStart!!))
                    setDateStart(
                        LocalDate(
                            previousMonth.year,
                            previousMonth.month,
                            day
                        )
                    )
                }
            }
        } else if (mBudgetType === BudgetType.Yearly) {
            mStart = min(12, max(1, mStart!!))
            mEnd = min(12, max(1, mEnd!!))
            setDateEnd(LocalDate(date.year, mEnd!!, 1).plus(1, DateTimeUnit.MONTH))
            if (mEnd!! > mStart!!) {
                setDateStart(LocalDate(date.year, mStart!!, 1))
            } else {
                if (date.month.number > mEnd!!) {
                    setDateStart(LocalDate(date.year, mStart!!, 1))
                    setDateEnd(dateEnd.date.plus(1, DateTimeUnit.YEAR))
                } else {
                    setDateStart(LocalDate(date.year, mStart!!, 1))
                }
            }
        }
    }

    val budgetDateEnd: LocalDateTime
        get() = dateEnd.date.minus(1, DateTimeUnit.DAY).atTime(dateEnd.time)

    private fun setDateStart(value: LocalDate) {
        dateStart = value.atTime(0, 0)
    }

    private fun setDateEnd(value: LocalDate) {
        dateEnd = value.atTime(0, 0)
    }
}
