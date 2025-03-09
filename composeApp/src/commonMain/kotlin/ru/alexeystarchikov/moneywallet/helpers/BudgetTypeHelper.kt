package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import ru.alexeystarchikov.moneywallet.models.BudgetType
import java.util.Calendar
import java.util.Date
import java.util.Locale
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
    private var mLocale: Locale

    @JvmOverloads
    constructor(
        budgetType: BudgetType,
        start: Int?,
        end: Int?,
        date: LocalDateTime = currentLocalDateTime()
    ) : this(budgetType, start, end, date, Locale.getDefault())

    internal constructor(budgetType: BudgetType, date: LocalDateTime, locale: Locale) {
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
        locale: Locale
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
                val calendar = Calendar.getInstance(mLocale)
                calendar.timeInMillis = date.toInstant(TimeZone.currentSystemDefault())
                    .toEpochMilliseconds()
                mEnd = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
            }

            mBudgetType === BudgetType.Yearly -> {
                mEnd = 12
            }
        }
    }

    private fun calculateDateRange(date: LocalDateTime) {
        dateStart = date
        dateEnd = dateStart
        val calendar = Calendar.getInstance(mLocale).apply {
            timeInMillis = date.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
        }
        if (mBudgetType === BudgetType.Weekly) {
            mStart = min(7, max(1, mStart!!))
            mEnd = min(7, max(1, mEnd!!))
            //Calculating first day of week: shifting back current day to a day of week, when shifting forward to a first day of week
            val fdow = calendar.firstDayOfWeek
            val dow = calendar[Calendar.DAY_OF_WEEK]
            var someDate = date.date.plus(-dow + fdow, DateTimeUnit.DAY)
            if (fdow != 1 && dow == 1) {
                someDate = someDate.minus(1, DateTimeUnit.WEEK)
            }
            setDateEnd(someDate.plus(mEnd!!, DateTimeUnit.DAY).toDate())
            if (mEnd!! > mStart!!) {
                setDateStart(someDate.plus(mStart!! - 1, DateTimeUnit.DAY).toDate())
            } else {
                if (dow > mEnd!! + 1) {
                    setDateStart(someDate.plus(mStart!! - 1, DateTimeUnit.DAY).toDate())
                    setDateEnd(
                        dateEnd.date
                            .plus(1, DateTimeUnit.WEEK)
                            .toDate()
                    )
                } else {
                    setDateStart(
                        someDate
                            .plus(-(dow - 1), DateTimeUnit.DAY)
                            .plus(-(7 - mStart!!), DateTimeUnit.DAY)
                            .toDate()
                    )
                }
            }
        } else if (mBudgetType === BudgetType.Monthly) {
            var daysInMonth = date.daysInMonth()
            if (mEnd!! > mStart!!) {
                var day = min(max(1, min(daysInMonth, max(1, mEnd!!))), daysInMonth)
                setDateEnd(
                    LocalDate(date.year, date.monthNumber, day).plus(1, DateTimeUnit.DAY).toDate()
                )
                day = min(daysInMonth, max(1, mStart!!))
                setDateStart(LocalDate(date.year, date.monthNumber, day).toDate())
            } else {
                if (date.dayOfMonth > mEnd!!) {
                    var day = min(max(1, min(daysInMonth, max(1, mStart!!))), daysInMonth)
                    setDateStart(LocalDate(date.year, date.monthNumber, day).toDate())
                    val nextMonthAfterStartDate = dateEnd.date.plus(1, DateTimeUnit.MONTH)
                    daysInMonth =
                        nextMonthAfterStartDate.daysInMonth()// calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                    day = min(daysInMonth, max(1, mEnd!!))
                    setDateEnd(
                        LocalDate(
                            nextMonthAfterStartDate.year,
                            nextMonthAfterStartDate.monthNumber,
                            day
                        ).toDate()
                    )
                } else {
                    var day = min(daysInMonth, max(1, mEnd!!))
                    setDateEnd(LocalDate(date.year, date.monthNumber, day).toDate())
                    val nextDayAfterEndDate = dateEnd.date.plus(1, DateTimeUnit.DAY)
                    daysInMonth = nextDayAfterEndDate.daysInMonth()
                    day = min(daysInMonth, max(1, mStart!!))
                    val previousMonth = nextDayAfterEndDate.minus(1, DateTimeUnit.MONTH)
                    setDateStart(
                        LocalDate(
                            previousMonth.year,
                            previousMonth.monthNumber,
                            day
                        ).toDate()
                    )
                }
            }
        } else if (mBudgetType === BudgetType.Yearly) {
            mStart = min(12, max(1, mStart!!))
            mEnd = min(12, max(1, mEnd!!))
            setDateEnd(LocalDate(date.year, mEnd!!, 1).plus(1, DateTimeUnit.MONTH).toDate())
            if (mEnd!! > mStart!!) {
                setDateStart(LocalDate(date.year, mStart!!, 1).toDate())
            } else {
                if (date.monthNumber > mEnd!!) {
                    setDateStart(LocalDate(date.year, mStart!!, 1).toDate())
                    setDateEnd(dateEnd.date.plus(1, DateTimeUnit.YEAR).toDate())
                } else {
                    setDateStart(LocalDate(date.year, mStart!!, 1).toDate())
                }
            }
        }
    }

    val budgetDateEnd: LocalDateTime
        get() = dateEnd.date.minus(1, DateTimeUnit.DAY).atTime(dateEnd.time)

    private fun setDateStart(value: Date) {
        dateStart = LocalDateTime.fromEpochMilliseconds(value.time)
    }

    private fun setDateEnd(value: Date) {
        dateEnd = LocalDateTime.fromEpochMilliseconds(value.time)
    }
}
