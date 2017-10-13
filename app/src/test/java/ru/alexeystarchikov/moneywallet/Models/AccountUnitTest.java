package ru.alexeystarchikov.moneywallet.Models;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Created by alexe on 06.10.2017.
 */

public class AccountUnitTest {

    @Test
    public void hasImage() throws Exception {
        Account account = new Account();
        assertEquals(false, account.hasImage());

        account.setImage(new byte[0]);
        assertEquals(false, account.hasImage());

        account.setImage(new byte[1]);
        assertEquals(true, account.hasImage());
    }

}
