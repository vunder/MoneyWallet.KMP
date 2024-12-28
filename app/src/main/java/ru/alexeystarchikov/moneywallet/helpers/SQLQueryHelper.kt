package ru.alexeystarchikov.moneywallet.helpers

import java.util.TimeZone
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
object SQLQueryHelper {
    @JvmStatic
    val currencyRateStatement: String
        get() = getCurrencyRateStatementForCurrencyInternal("Account.CurrencyCurrencyID", "'now'", "Rate")

    @JvmStatic
    fun getCurrencyRateStatementForCurrency(
            currencyId: String = "?",
            date: String = "'now'"): String {
        return getCurrencyRateStatementForCurrencyInternal(currencyId, date, "Rate")
    }

    @JvmStatic
    fun getCurrencyRateStatementForCurrency(
            currencyId: String = "?"): String {
        return try {
            Uuid.parse(currencyId)
            getCurrencyRateStatementForCurrencyInternal("'$currencyId'", "'now'", "Rate")
        } catch (ex: Exception) {
            getCurrencyRateStatementForCurrencyInternal(currencyId, "'now'", "Rate")
        }
    }

    //    public static String getCurrencyRateDateStatementForCurrency(
    //            String currencyId /*= "?"*/,
    //            String date /*= "'now'"*/)
    //    {
    //        return getCurrencyRateStatementForCurrencyInternal(currencyId, date, "Date");
    //    }
    private fun getCurrencyRateStatementForCurrencyInternal(
            currencyId: String = "?",
            date: String = "'now'",
            field: String = "Rate"): String {
        val seconds = TimeZone.getDefault().rawOffset / 1000
        return String.format("SELECT %s FROM (SELECT *, min(abs(strftime('%%s', %s)-strftime('%%s', Date)+(%s))) as diff FROM CurrencyRate WHERE ParentCurrencyCurrencyID=%s)", field, date, seconds.toString(), currencyId)
        //return String.Format("SELECT Rate FROM CurrencyRate CR_a WHERE CR_a.ParentCurrencyCurrencyID={0} ORDER BY Date DESC LIMIT 1", currencyId);
        //return String.Format("SELECT Rate FROM CurrencyRate CR_a WHERE abs(strftime('%s', {2})-strftime('%s', Date)+({0}))=(SELECT min(abs(strftime('%s', {2})-strftime('%s', Date)+({0}))) FROM CurrencyRate CR_b WHERE  CR_b.ParentCurrencyCurrencyID=CR_a.ParentCurrencyCurrencyID) AND (CR_a.ParentCurrencyCurrencyID={1})", (int)(TimeZoneInfo.Local.BaseUtcOffset.TotalSeconds), currencyId, date);
    }
}
