package ru.alexeystarchikov.moneywallet.models;

import org.junit.Assert;
import org.junit.Test;

import java.math.BigDecimal;

public class SplitUnitTest {
    @Test
    public void not_equals_project_with_null() {
        Split obj1 = new Split();
        obj1.setCategoryId(1);
        obj1.setAmount(BigDecimal.TEN);

        Split obj2 = new Split();
        obj2.setCategoryId(1);
        obj2.setProjectId(2);
        obj2.setAmount(BigDecimal.TEN);
        Assert.assertNotEquals(obj1, obj2);
    }

    @Test
    public void not_equals_project() {
        Split obj1 = new Split();
        obj1.setCategoryId(1);
        obj1.setProjectId(10);
        obj1.setAmount(BigDecimal.TEN);
        obj1.setMemo("foo");

        Split obj2 = new Split();
        obj2.setCategoryId(1);
        obj2.setProjectId(2);
        obj2.setAmount(BigDecimal.TEN);
        obj2.setMemo("foo");
        Assert.assertNotEquals(obj1, obj2);
    }

    @Test
    public void not_equals_memo_null_and_non_null() {
        Split obj1 = new Split();
        obj1.setCategoryId(1);
        obj1.setProjectId(2);
        obj1.setAmount(BigDecimal.TEN);

        Split obj2 = new Split();
        obj2.setCategoryId(1);
        obj2.setProjectId(2);
        obj2.setAmount(BigDecimal.TEN);
        obj2.setMemo("fff");
        Assert.assertNotEquals(obj1, obj2);
    }

    @Test
    public void not_equals_memo() {
        Split obj1 = new Split();
        obj1.setCategoryId(1);
        obj1.setProjectId(2);
        obj1.setMemo("a b c");

        Split obj2 = new Split();
        obj2.setCategoryId(1);
        obj2.setProjectId(2);
        obj2.setMemo("fff");
        Assert.assertNotEquals(obj1, obj2);
    }

    @Test
    public void equals_memo_null() {
        Split obj1 = new Split();
        obj1.setCategoryId(1);
        obj1.setProjectId(2);

        Split obj2 = new Split();
        obj2.setCategoryId(1);
        obj2.setProjectId(2);
        Assert.assertEquals(obj1, obj2);
    }

    @Test
    public void equals_memo_null_non_null() {
        Split obj1 = new Split();
        obj1.setCategoryId(1);
        obj1.setProjectId(2);
        obj1.setMemo("memo N1");

        Split obj2 = new Split();
        obj2.setCategoryId(1);
        obj2.setProjectId(2);
        obj2.setMemo("memo N1");
        Assert.assertEquals(obj1, obj2);
    }
}
