package ru.alexeystarchikov.moneywallet.helpers;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ReviewHelper {

    private Date mDayStart;
    private Date mDayEnd;
    private Date mWeekStart;
    private Date mWeekEnd;
    private Date mMonthStart;
    private Date mMonthEnd;

    public ReviewHelper() {
        calculateDates();
    }

    private void calculateDates() {
        Calendar calendar = Calendar.getInstance(Locale.getDefault());
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        mDayStart = calendar.getTime();
        calendar.add(Calendar.DATE, 1);
        mDayEnd = calendar.getTime();

        calendar = Calendar.getInstance(Locale.getDefault());
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        int dow = calendar.get(Calendar.DAY_OF_WEEK);
        int fdow = calendar.getFirstDayOfWeek();
        calendar.add(Calendar.DATE, -dow + fdow);
        mWeekStart = calendar.getTime();
        calendar.add(Calendar.DATE, 7);
        mWeekEnd = calendar.getTime();

        calendar = Calendar.getInstance(Locale.getDefault());
        calendar.set(Calendar.AM_PM, Calendar.AM);
        calendar.set(Calendar.HOUR, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        mMonthStart = calendar.getTime();
        calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));
        calendar.add(Calendar.DATE, 1);
        mMonthEnd = calendar.getTime();
    }

    public Date getDayStart() {
        return mDayStart;
    }

    public Date getDayEnd() {
        return mDayEnd;
    }

    public Date getWeekStart() {
        return mWeekStart;
    }

    public Date getWeekEnd() {
        return mWeekEnd;
    }

    public Date getMonthStart() {
        return mMonthStart;
    }

    public Date getMonthEnd() {
        return mMonthEnd;
    }

}
