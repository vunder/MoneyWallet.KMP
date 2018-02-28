package ru.alexeystarchikov.moneywallet.helpers;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Models.BudgetType;

public class BudgetTypeHelper {

    private BudgetType mBudgetType;
    private Integer mStart;
    private Integer mEnd;
    private Date mDateStart;
    private Date mDateEnd;
    private Locale mLocale;

    public BudgetTypeHelper(BudgetType budgetType, Integer start, Integer end) {
        Date date = Calendar.getInstance(Locale.getDefault()).getTime();
        mBudgetType = budgetType;
        mLocale = Locale.getDefault();
        if (start == null || end == null) {
            defaultRange(date);
        } else {
            mStart = start;
            mEnd = end;
        }
        calculateDateRange(date);
    }

//    BudgetTypeHelper(BudgetType budgetType, int start, int end, Date date) {
//        this(budgetType, start, end, date, Locale.getDefault());
//    }

//    BudgetTypeHelper(BudgetType budgetType, int start, int end, Date date, Locale locale) {
//        mBudgetType = budgetType;
//        mStart = start;
//        mEnd = end;
//        mLocale = locale;
//        calculateDateRange(date);
//    }

//    public BudgetTypeHelper(BudgetType budgetType, int start, int end) {
//        this(budgetType, start, end, Calendar.getInstance(Locale.getDefault()).getTime());
//    }

    BudgetTypeHelper(BudgetType budgetType, Date date) {
        mBudgetType = budgetType;
        mLocale = Locale.getDefault();
        defaultRange(date);
        calculateDateRange(date);
    }

//    BudgetTypeHelper(BudgetType budgetType, Date date, Locale locale) {
//        mBudgetType = budgetType;
//        mLocale = locale;
//        defaultRange(date);
//        calculateDateRange(date);
//    }

    public BudgetTypeHelper(BudgetType budgetType) {
        this(budgetType, Calendar.getInstance(Locale.getDefault()).getTime());
    }

//    public BudgetTypeHelper(BudgetType budgetType, Locale locale) {
//        this(budgetType, Calendar.getInstance(locale).getTime(), locale);
//    }

    private void defaultRange(Date date) {
        mStart = 1;
        if (mBudgetType == BudgetType.Weekly) {
            mEnd = 7;
        } else if (mBudgetType == BudgetType.Monthly) {
            Calendar calendar = Calendar.getInstance(mLocale);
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
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.setTime(date);
        resetTime(calendar);
        if (mBudgetType == BudgetType.Weekly) {
            mStart = Math.min(7, Math.max(1, mStart));
            mEnd = Math.min(7, Math.max(1, mEnd));
            //Calculating first day of week: shifting back current day to a day of week, when shifting forward to a first day of week
            int fdow = calendar.getFirstDayOfWeek();
            int dow = calendar.get(Calendar.DAY_OF_WEEK);
            calendar.add(Calendar.DATE, - dow + fdow);
            if ((fdow != 1) && (dow == 1)) {
                calendar.add(Calendar.DATE, -7);
            }
            Calendar calendarEnd = Calendar.getInstance(mLocale);
            calendarEnd.setTime(calendar.getTime());
            calendarEnd.add(Calendar.DATE, mEnd);
            mDateEnd = calendarEnd.getTime();
            if (mEnd > mStart) {
                calendar.add(Calendar.DATE, mStart - 1);
                mDateStart = calendar.getTime();
            } else {
                if (dow > (mEnd + 1)) {
                    calendar.add(Calendar.DATE, mStart - 1);
                    mDateStart = calendar.getTime();
                    calendarEnd.add(Calendar.DATE, 7);
                    mDateEnd = calendarEnd.getTime();
                } else {
                    calendar.add(Calendar.DATE, -(dow - 1));
                    calendar.add(Calendar.DATE, -(7 - mStart));
                    mDateStart = calendar.getTime();
                }
            }
        } else if (mBudgetType == BudgetType.Monthly) {
            int daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
            if (mEnd > mStart) {
                int day = Math.min(Math.max(1, Math.min(daysInMonth, Math.max(1, mEnd))), daysInMonth);
                calendar.set(Calendar.DAY_OF_MONTH, day);
                calendar.add(Calendar.DATE, 1);
                mDateEnd = calendar.getTime();

                calendar = Calendar.getInstance(mLocale);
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
                    //calendar.add(Calendar.DATE, 1);
                    mDateEnd = calendar.getTime();
                } else {
                    int day = Math.min(daysInMonth, Math.max(1, mEnd));
                    calendar.set(Calendar.DAY_OF_MONTH, day);
                    mDateEnd = calendar.getTime();
                    calendar.add(Calendar.DATE, 1);
                    daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH);
                    calendar.add(Calendar.MONTH, -1);
                    day = Math.min(daysInMonth, Math.max(1, mStart));
                    calendar.set(Calendar.DAY_OF_MONTH, day);
                    mDateStart = calendar.getTime();
                }
            }
        } else if (mBudgetType == BudgetType.Yearly) {
            mStart = Math.min(12, Math.max(1, mStart));
            mEnd = Math.min(12, Math.max(1, mEnd));
            calendar.set(calendar.get(Calendar.YEAR), mEnd - 1, 1);
            calendar.add(Calendar.MONTH, 1);
            mDateEnd = calendar.getTime();
            calendar.add(Calendar.MONTH, -1);
            if (mEnd > mStart) {
                calendar.set(calendar.get(Calendar.YEAR), mStart - 1, 1);
                mDateStart = calendar.getTime();
            } else {
                calendar.setTime(date);
                resetTime(calendar);
                if (calendar.get(Calendar.MONTH) > (mEnd - 1)) {
                    calendar.set(calendar.get(Calendar.YEAR), mStart - 1, 1);
                    mDateStart = calendar.getTime();
                    calendar.setTime(mDateEnd);
                    calendar.add(Calendar.YEAR, 1);
                    mDateEnd = calendar.getTime();
                } else {
                    calendar.add(Calendar.YEAR, -1);
                    calendar.set(calendar.get(Calendar.YEAR), mStart - 1, 1);
                    mDateStart = calendar.getTime();
                }
            }
        }
    }

    public Date getDateStart() {
        return mDateStart;
    }

    public Date getDateEnd() {
        return mDateEnd;
    }

    public Date getBudgetDateEnd() {
        Calendar calendar = Calendar.getInstance(mLocale);
        calendar.setTime(mDateEnd);
        calendar.add(Calendar.DATE, -1);
        return calendar.getTime();
    }

}
