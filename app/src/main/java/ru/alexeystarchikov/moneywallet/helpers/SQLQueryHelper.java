package ru.alexeystarchikov.moneywallet.helpers;

import java.util.Locale;
import java.util.TimeZone;

public class SQLQueryHelper {

    public static String getCurrencyRateStatement()
    {
        return getCurrencyRateStatementForCurrencyInternal("Account.CurrencyCurrencyID", "'now'", "Rate");
    }

    public static String getCurrencyRateStatementForCurrency(
            String currencyId /*= "?"*/,
            String date /*= "'now'"*/)
    {
        return getCurrencyRateStatementForCurrencyInternal(currencyId, date, "Rate");
    }

    public static String getCurrencyRateStatementForCurrency(
            String currencyId /*= "?"*/)
    {
        return getCurrencyRateStatementForCurrencyInternal(currencyId, "'now'", "Rate");
    }

//    public static String getCurrencyRateDateStatementForCurrency(
//            String currencyId /*= "?"*/,
//            String date /*= "'now'"*/)
//    {
//        return getCurrencyRateStatementForCurrencyInternal(currencyId, date, "Date");
//    }

    private static String getCurrencyRateStatementForCurrencyInternal(
            String currencyId /*= "?"*/,
            String date /*= "'now'"*/,
            String field /*= "Rate"*/)
    {
        int seconds = TimeZone.getDefault().getRawOffset() / 1000;
        return String.format(Locale.getDefault(),"SELECT %s FROM (SELECT *, min(abs(strftime('%%s', %s)-strftime('%%s', Date)+(%d))) as diff FROM CurrencyRate WHERE ParentCurrencyCurrencyID=%s)", field, date, seconds, currencyId);
        //return String.Format("SELECT Rate FROM CurrencyRate CR_a WHERE CR_a.ParentCurrencyCurrencyID={0} ORDER BY Date DESC LIMIT 1", currencyId);
        //return String.Format("SELECT Rate FROM CurrencyRate CR_a WHERE abs(strftime('%s', {2})-strftime('%s', Date)+({0}))=(SELECT min(abs(strftime('%s', {2})-strftime('%s', Date)+({0}))) FROM CurrencyRate CR_b WHERE  CR_b.ParentCurrencyCurrencyID=CR_a.ParentCurrencyCurrencyID) AND (CR_a.ParentCurrencyCurrencyID={1})", (int)(TimeZoneInfo.Local.BaseUtcOffset.TotalSeconds), currencyId, date);
    }

}
