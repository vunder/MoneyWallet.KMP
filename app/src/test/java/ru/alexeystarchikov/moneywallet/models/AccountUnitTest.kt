package ru.alexeystarchikov.moneywallet.models;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class AccountUnitTest {
    @Test
    public void hasImage_no_image() throws Exception {
        Account account = new Account();
        assertFalse(account.hasImage());
    }

    @Test
    public void hasImage_empty_image() throws Exception {
        Account account = new Account();
        account.setImage(new byte[0]);
        assertFalse(account.hasImage());
    }

    @Test
    public void hasImage_some_image() throws Exception {
        Account account = new Account();
        account.setImage(new byte[1]);
        assertTrue(account.hasImage());
    }

    @Test
    public void not_equals_by_id() {
        Account account1 = new Account();
        account1.setId(1);
        account1.setName("1");

        Account account2 = new Account();
        account2.setId(2);
        account2.setName("1");

        assertNotEquals(account1, account2);
    }

    @Test
    public void not_equals_by_name() {
        Account account1 = new Account();
        account1.setId(1);
        account1.setName("1");

        Account account2 = new Account();
        account2.setId(1);
        account2.setName("2");

        assertNotEquals(account1, account2);
    }

    @Test
    public void not_equals_by_description() {
        Account account1 = new Account();
        account1.setId(1);
        account1.setName("1");

        Account account2 = new Account();
        account2.setId(1);
        account2.setName("1");
        account2.setDescription("1");

        assertNotEquals(account1, account2);
    }

    @Test
    public void equals_with_id() {
        Account account1 = new Account();
        account1.setId(1);

        Account account2 = new Account();
        account2.setId(1);

        assertEquals(account1, account2);
    }

    @Test
    public void equals_with_name() {
        Account account1 = new Account();
        account1.setId(1);
        account1.setName("qqq");

        Account account2 = new Account();
        account2.setId(1);
        account2.setName("qqq");

        assertEquals(account1, account2);
    }

    @Test
    public void equals_with_description() {
        Account account1 = new Account();
        account1.setId(1);
        account1.setDescription("qqq");

        Account account2 = new Account();
        account2.setId(1);
        account2.setDescription("qqq");

        assertEquals(account1, account2);
    }

    @Test
    public void equals_with_all() {
        Account account1 = new Account();
        account1.setId(1);
        account1.setName("aaa");
        account1.setDescription("qqq");

        Account account2 = new Account();
        account2.setId(1);
        account2.setName("aaa");
        account2.setDescription("qqq");

        assertEquals(account1, account2);
    }
}
