package ru.alexeystarchikov.moneywallet.helpers

import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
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
        var calendar = Calendar.getInstance(mLocale).apply {
            timeInMillis = date.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds()
            resetTime()
        }
        if (mBudgetType === BudgetType.Weekly) {
            mStart = min(7, max(1, mStart!!))
            mEnd = min(7, max(1, mEnd!!))
            //Calculating first day of week: shifting back current day to a day of week, when shifting forward to a first day of week
            val fdow = calendar.firstDayOfWeek
            val dow = calendar[Calendar.DAY_OF_WEEK]
            calendar.add(Calendar.DATE, -dow + fdow)
            if (fdow != 1 && dow == 1) {
                calendar.add(Calendar.DATE, -7)
            }
            val calendarEnd = Calendar.getInstance(mLocale)
            calendarEnd.time = calendar.time
            calendarEnd.add(Calendar.DATE, mEnd!!)
            setDateEnd(calendarEnd.time)
            if (mEnd!! > mStart!!) {
                calendar.add(Calendar.DATE, mStart!! - 1)
                setDateStart(calendar.time)
            } else {
                if (dow > mEnd!! + 1) {
                    calendar.add(Calendar.DATE, mStart!! - 1)
                    setDateStart(calendar.time)
                    calendarEnd.add(Calendar.DATE, 7)
                    setDateEnd(calendarEnd.time)
                } else {
                    calendar.add(Calendar.DATE, -(dow - 1))
                    calendar.add(Calendar.DATE, -(7 - mStart!!))
                    setDateStart(calendar.time)
                }
            }
        } else if (mBudgetType === BudgetType.Monthly) {
            var daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
            if (mEnd!! > mStart!!) {
                var day = min(max(1, min(daysInMonth, max(1, mEnd!!))), daysInMonth)
                calendar[Calendar.DAY_OF_MONTH] = day
                calendar.add(Calendar.DATE, 1)
                setDateEnd(calendar.time)
                calendar = Calendar.getInstance(mLocale).apply {
                    timeInMillis = date.toInstant(TimeZone.currentSystemDefault())
                        .toEpochMilliseconds()
                    resetTime()
                }
                day = min(daysInMonth, max(1, mStart!!))
                calendar[Calendar.DAY_OF_MONTH] = day
                setDateStart(calendar.time)
            } else {
                if (calendar[Calendar.DAY_OF_MONTH] > mEnd!!) {
                    var day = min(max(1, min(daysInMonth, max(1, mStart!!))), daysInMonth)
                    calendar[Calendar.DAY_OF_MONTH] = day
                    setDateStart(calendar.time)
                    calendar.add(Calendar.MONTH, 1)
                    daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                    day = min(daysInMonth, max(1, mEnd!!))
                    calendar[Calendar.DAY_OF_MONTH] = day
                    //calendar.add(Calendar.DATE, 1);
                    setDateEnd(calendar.time)
                } else {
                    var day = min(daysInMonth, max(1, mEnd!!))
                    calendar[Calendar.DAY_OF_MONTH] = day
                    setDateEnd(calendar.time)
                    calendar.add(Calendar.DATE, 1)
                    daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                    calendar.add(Calendar.MONTH, -1)
                    day = min(daysInMonth, max(1, mStart!!))
                    calendar[Calendar.DAY_OF_MONTH] = day
                    setDateStart(calendar.time)
                }
            }
        } else if (mBudgetType === BudgetType.Yearly) {
            mStart = min(12, max(1, mStart!!))
            mEnd = min(12, max(1, mEnd!!))
            calendar[calendar[Calendar.YEAR], mEnd!! - 1] = 1
            calendar.add(Calendar.MONTH, 1)
            setDateEnd(calendar.time)
            calendar.add(Calendar.MONTH, -1)
            if (mEnd!! > mStart!!) {
                calendar[calendar[Calendar.YEAR], mStart!! - 1] = 1
                setDateStart(calendar.time)
            } else {
                calendar.timeInMillis = date.toInstant(TimeZone.currentSystemDefault())
                    .toEpochMilliseconds()
                calendar.resetTime()
                if (calendar[Calendar.MONTH] > mEnd!! - 1) {
                    calendar[calendar[Calendar.YEAR], mStart!! - 1] = 1
                    setDateStart(calendar.time)
                    calendar.timeInMillis = dateEnd.toInstant(TimeZone.currentSystemDefault())
                        .toEpochMilliseconds()
                    calendar.add(Calendar.YEAR, 1)
                    setDateEnd(calendar.time)
                } else {
                    calendar.add(Calendar.YEAR, -1)
                    calendar[calendar[Calendar.YEAR], mStart!! - 1] = 1
                    setDateStart(calendar.time)
                }
            }
        }
    }

    val budgetDateEnd: LocalDateTime
        get() = dateEnd.date.minus(1, DateTimeUnit.DAY).atTime(dateEnd.time)

    private fun setDateStart(value: Date) {
        dateStart = Instant.fromEpochMilliseconds(value.time).toLocalDateTime(TimeZone.currentSystemDefault())
    }

    private fun setDateEnd(value: Date) {
        dateEnd = Instant.fromEpochMilliseconds(value.time).toLocalDateTime(TimeZone.currentSystemDefault())
    }
}
