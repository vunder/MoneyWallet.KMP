package ru.alexeystarchikov.moneywallet.helpers;

import java.util.Calendar;
import java.util.Date;

import ru.alexeystarchikov.moneywallet.Models.BudgetType;

/**
 * Created by alexe on 13.10.2017.
 */

public class BudgetTypeHelper {

    private BudgetType mBudgetType;
    private Integer mStart;
    private Integer mEnd;
    private Date mDateStart;
    private Date mDateEnd;

    public BudgetTypeHelper(BudgetType budgetType, int start, int end, Date date) {
        mBudgetType = budgetType;
        mStart = start;
        mEnd = end;
        calculateDateRange(date);
    }

    public BudgetTypeHelper(BudgetType budgetType, int start, int end) {
        this(budgetType, start, end, Calendar.getInstance().getTime());
    }

    public BudgetTypeHelper(BudgetType budgetType, Date date) {
        mBudgetType = budgetType;
        defaultRange(date);
        calculateDateRange(date);
    }

    public BudgetTypeHelper(BudgetType budgetType) {
        this(budgetType, Calendar.getInstance().getTime());
    }

    private void defaultRange(Date date) {
        mStart = 1;
        if (mBudgetType == BudgetType.Weekly) {
            mEnd = 7;
        } else if (mBudgetType == BudgetType.Monthly) {
            Calendar calendar = Calendar.getInstance();
            calendar.setTime(date);
            mEnd = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
        } else if (mBudgetType == BudgetType.Yearly) {
            mEnd = 12;
        }
    }

    private void resetTime(Calendar calendar) {
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }

    private void calculateDateRange(Date date) {
        mDateStart = date;
        mDateEnd = mDateStart;
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(date);
        resetTime(calendar);
        if (mBudgetType == BudgetType.Monthly.Weekly) {
        } else if (mBudgetType == BudgetType.Monthly.Monthly) {
            int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
            if (mEnd > mStart) {
                int day = Math.min(Math.max(1, Math.min(daysInMonth, Math.max(1, mEnd))), daysInMonth);
                calendar.set(Calendar.DAY_OF_MONTH, day);
                mDateEnd = calendar.getTime();
                calendar.add(Calendar.DATE, 1);
                mDateEnd = calendar.getTime();

                calendar = Calendar.getInstance();
                calendar.setTime(date);
                resetTime(calendar);
                day = Math.min(daysInMonth, Math.max(1, mStart));
                calendar.set(Calendar.DAY_OF_MONTH, day);
                mDateStart = calendar.getTime();
            } else {
                if (calendar.get(Calendar.DAY_OF_MONTH) > mEnd) {
                    int day = Math.min(Math.max(1, Math.min(daysInMonth, Math.max(1, mStart))), daysInMonth);
                    calendar.set(Calendar.DAY_OF_MONTH, day);
                    mDateStart = calendar.getTime();
                    calendar.add(Calendar.MONTH, 1);
                    daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
                    day = Math.min(daysInMonth, Math.max(1, mEnd));
                    calendar.set(Calendar.DAY_OF_MONTH, day);
                    calendar.add(Calendar.DATE, 1);
                    mDateEnd = calendar.getTime();
                } else {
                    int day = Math.min(daysInMonth, Math.max(1, mEnd));
                    calendar.set(Calendar.DAY_OF_MONTH, day);
                    calendar.add(Calendar.DATE, 1);
                    mDateEnd = calendar.getTime();
                    daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
                    calendar.add(Calendar.MONTH, -1);
                    day = Math.min(daysInMonth, Math.max(1, mStart));
                    calendar.set(Calendar.DAY_OF_MONTH, day);
                    mDateStart = calendar.getTime();
                }
            }
        } else if (mBudgetType == BudgetType.Yearly) {
        }
    }

    public Date getDateStart() {
        return mDateStart;
    }

    public Date getDateEnd() {
        return mDateEnd;
    }
}
