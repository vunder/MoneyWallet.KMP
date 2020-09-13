package ru.alexeystarchikov.moneywallet.models;

import org.junit.Test;

import java.math.BigDecimal;
import java.text.DecimalFormatSymbols;

import static org.junit.Assert.assertEquals;

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * @see <a href="http://d.android.com/tools/testing">Testing documentation</a>
 */
public class CurrencyUnitTest {

    @Test
    public void amountToText_Prefix_isCorrect() throws Exception {
        Currency currency = new Currency("", "$", 2, "USD", true, true);
        BigDecimal amount = BigDecimal.valueOf(450.24);
        char decimalChar = DecimalFormatSymbols.getInstance().getDecimalSeparator();
        assertEquals("Default convertion", "$450"+ decimalChar +"24", currency.amountToText(amount));
        assertEquals("With suffix", "$450"+ decimalChar +"24", currency.amountToText(amount, true));
        assertEquals("Without suffix", "450"+ decimalChar +"24", currency.amountToText(amount, false));
    }

    @Test
    public void amountToText_Suffix_isCorrect() throws Exception {
        Currency currency = new Currency("", "$", 2, "USD", false, true);
        BigDecimal amount = BigDecimal.valueOf(450.24);
        char decimalChar = DecimalFormatSymbols.getInstance().getDecimalSeparator();
        assertEquals("Default convertion", "450" + decimalChar + "24$", currency.amountToText(amount));
        assertEquals("With suffix", "450" + decimalChar + "24$", currency.amountToText(amount, true));
        assertEquals("Without suffix", "450" + decimalChar + "24", currency.amountToText(amount, false));
    }

}
