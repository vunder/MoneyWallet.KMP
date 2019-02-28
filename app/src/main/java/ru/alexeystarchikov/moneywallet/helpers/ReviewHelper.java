package ru.alexeystarchikov.moneywallet.helpers;

import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.DateTimeUtils;

public class ReviewHelper {

    private Date mDayStart;
    private Date mDayEnd;
    private Date mWeekStart;
    private Date mWeekEnd;
    private Date mMonthStart;
    private Date mMonthEnd;

    ReviewHelper(Locale locale, Date date) {
        calculateDates(locale, date);
    }

    public ReviewHelper() {
        this(Locale.getDefault(), Calendar.getInstance(Locale.getDefault()).getTime());
    }

    private void calculateDates(Locale locale, Date date) {
        Calendar calendar = Calendar.getInstance(locale);
        calendar.setTime(date);
        DateTimeUtils.resetTime(calendar);
        mDayStart = calendar.getTime();
        calendar.add(Calendar.DATE, 1);
        mDayEnd = calendar.getTime();

        calendar = Calendar.getInstance(locale);
        calendar.setTime(date);
        DateTimeUtils.resetTime(calendar);
        int dow = calendar.get(Calendar.DAY_OF_WEEK);
        if (dow == 1)
            dow = 8;
        int fdow = calendar.getFirstDayOfWeek();
        if (fdow == 1) {
            fdow = 8;
            calendar.add(Calendar.DATE, dow - fdow - 1);
        } else {
            calendar.add(Calendar.DATE, -dow + fdow);
        }
        mWeekStart = calendar.getTime();
        calendar.add(Calendar.DATE, 7);
        mWeekEnd = calendar.getTime();

        calendar = Calendar.getInstance(locale);
        calendar.setTime(date);
        DateTimeUtils.resetTime(calendar);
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
