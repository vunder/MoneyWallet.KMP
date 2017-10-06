package ru.alexeystarchikov.moneywallet;

import org.junit.Test;

import static org.junit.Assert.*;

import java.math.BigDecimal;

import ru.alexeystarchikov.moneywallet.Models.Currency;

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * @see <a href="http://d.android.com/tools/testing">Testing documentation</a>
 */
public class CurrencyUnitTest {
    @Test
    public void amountToText_isCorrect() throws Exception {
        Currency currency = new Currency("", "$", 2, "USD", true, true);
        BigDecimal amount = BigDecimal.valueOf(450.24);
        assertEquals("$450.24", currency.amountToText(amount));
        assertEquals("$450.24", currency.amountToText(amount, true));
        assertEquals("450.24", currency.amountToText(amount, false));
    }
}
