package ru.alexeystarchikov.moneywallet.helpers

import ru.alexeystarchikov.moneywallet.helpers.DateTimeHelper.resetTime
import ru.alexeystarchikov.moneywallet.models.BudgetType
import java.util.*
import kotlin.math.max
import kotlin.math.min

class BudgetTypeHelper {
    private var mBudgetType: BudgetType
    private var mStart: Int? = null
    private var mEnd: Int? = null
    var dateStart: Date = Date()
        private set
    var dateEnd: Date = Date()
        private set
    private var mLocale: Locale

    @JvmOverloads
    constructor(budgetType: BudgetType, start: Int?, end: Int?, date: Date = Calendar.getInstance(Locale.getDefault()).time) : this(budgetType, start, end, date, Locale.getDefault())

    internal constructor(budgetType: BudgetType, date: Date, locale: Locale) {
        mBudgetType = budgetType
        mLocale = locale
        defaultRange(date)
        calculateDateRange(date)
    }

    internal constructor(budgetType: BudgetType, start: Int?, end: Int?, date: Date, locale: Locale) {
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

    private fun defaultRange(date: Date) {
        mStart = 1
        when {
            mBudgetType === BudgetType.Weekly -> {
                mEnd = 7
            }
            mBudgetType === BudgetType.Monthly -> {
                val calendar = Calendar.getInstance(mLocale)
                calendar.time = date
                mEnd = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
            }
            mBudgetType === BudgetType.Yearly -> {
                mEnd = 12
            }
        }
    }

    private fun calculateDateRange(date: Date) {
        dateStart = date
        dateEnd = dateStart
        var calendar = Calendar.getInstance(mLocale)
        calendar.time = date
        resetTime(calendar)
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
            dateEnd = calendarEnd.time
            if (mEnd!! > mStart!!) {
                calendar.add(Calendar.DATE, mStart!! - 1)
                dateStart = calendar.time
            } else {
                if (dow > mEnd!! + 1) {
                    calendar.add(Calendar.DATE, mStart!! - 1)
                    dateStart = calendar.time
                    calendarEnd.add(Calendar.DATE, 7)
                    dateEnd = calendarEnd.time
                } else {
                    calendar.add(Calendar.DATE, -(dow - 1))
                    calendar.add(Calendar.DATE, -(7 - mStart!!))
                    dateStart = calendar.time
                }
            }
        } else if (mBudgetType === BudgetType.Monthly) {
            var daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
            if (mEnd!! > mStart!!) {
                var day = min(max(1, min(daysInMonth, max(1, mEnd!!))), daysInMonth)
                calendar[Calendar.DAY_OF_MONTH] = day
                calendar.add(Calendar.DATE, 1)
                dateEnd = calendar.time
                calendar = Calendar.getInstance(mLocale)
                calendar.time = date
                resetTime(calendar)
                day = min(daysInMonth, max(1, mStart!!))
                calendar[Calendar.DAY_OF_MONTH] = day
                dateStart = calendar.time
            } else {
                if (calendar[Calendar.DAY_OF_MONTH] > mEnd!!) {
                    var day = min(max(1, min(daysInMonth, max(1, mStart!!))), daysInMonth)
                    calendar[Calendar.DAY_OF_MONTH] = day
                    dateStart = calendar.time
                    calendar.add(Calendar.MONTH, 1)
                    daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                    day = min(daysInMonth, max(1, mEnd!!))
                    calendar[Calendar.DAY_OF_MONTH] = day
                    //calendar.add(Calendar.DATE, 1);
                    dateEnd = calendar.time
                } else {
                    var day = min(daysInMonth, max(1, mEnd!!))
                    calendar[Calendar.DAY_OF_MONTH] = day
                    dateEnd = calendar.time
                    calendar.add(Calendar.DATE, 1)
                    daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
                    calendar.add(Calendar.MONTH, -1)
                    day = min(daysInMonth, max(1, mStart!!))
                    calendar[Calendar.DAY_OF_MONTH] = day
                    dateStart = calendar.time
                }
            }
        } else if (mBudgetType === BudgetType.Yearly) {
            mStart = min(12, max(1, mStart!!))
            mEnd = min(12, max(1, mEnd!!))
            calendar[calendar[Calendar.YEAR], mEnd!! - 1] = 1
            calendar.add(Calendar.MONTH, 1)
            dateEnd = calendar.time
            calendar.add(Calendar.MONTH, -1)
            if (mEnd!! > mStart!!) {
                calendar[calendar[Calendar.YEAR], mStart!! - 1] = 1
                dateStart = calendar.time
            } else {
                calendar.time = date
                resetTime(calendar)
                if (calendar[Calendar.MONTH] > mEnd!! - 1) {
                    calendar[calendar[Calendar.YEAR], mStart!! - 1] = 1
                    dateStart = calendar.time
                    calendar.time = dateEnd
                    calendar.add(Calendar.YEAR, 1)
                    dateEnd = calendar.time
                } else {
                    calendar.add(Calendar.YEAR, -1)
                    calendar[calendar[Calendar.YEAR], mStart!! - 1] = 1
                    dateStart = calendar.time
                }
            }
        }
    }

    val budgetDateEnd: Date
        get() {
            val calendar = Calendar.getInstance(mLocale)
            calendar.time = dateEnd
            calendar.add(Calendar.DATE, -1)
            return calendar.time
        }
}
