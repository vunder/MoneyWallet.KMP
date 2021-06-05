package ru.alexeystarchikov.moneywallet.models

import org.junit.Assert
import org.junit.Test
import java.math.BigDecimal

class SplitUnitTest {
    @Test
    fun not_equals_project_with_null() {
        val obj1 = Split()
        obj1.categoryId = 1
        obj1.amount = BigDecimal.TEN
        val obj2 = Split()
        obj2.categoryId = 1
        obj2.projectId = 2
        obj2.amount = BigDecimal.TEN
        Assert.assertNotEquals(obj1, obj2)
    }

    @Test
    fun not_equals_project() {
        val obj1 = Split()
        obj1.categoryId = 1
        obj1.projectId = 10
        obj1.amount = BigDecimal.TEN
        obj1.memo = "foo"
        val obj2 = Split()
        obj2.categoryId = 1
        obj2.projectId = 2
        obj2.amount = BigDecimal.TEN
        obj2.memo = "foo"
        Assert.assertNotEquals(obj1, obj2)
    }

    @Test
    fun not_equals_memo_null_and_non_null() {
        val obj1 = Split()
        obj1.categoryId = 1
        obj1.projectId = 2
        obj1.amount = BigDecimal.TEN
        val obj2 = Split()
        obj2.categoryId = 1
        obj2.projectId = 2
        obj2.amount = BigDecimal.TEN
        obj2.memo = "fff"
        Assert.assertNotEquals(obj1, obj2)
    }

    @Test
    fun not_equals_memo() {
        val obj1 = Split()
        obj1.categoryId = 1
        obj1.projectId = 2
        obj1.memo = "a b c"
        val obj2 = Split()
        obj2.categoryId = 1
        obj2.projectId = 2
        obj2.memo = "fff"
        Assert.assertNotEquals(obj1, obj2)
    }

    @Test
    fun equals_memo_null() {
        val obj1 = Split()
        obj1.categoryId = 1
        obj1.projectId = 2
        val obj2 = Split()
        obj2.categoryId = 1
        obj2.projectId = 2
        Assert.assertEquals(obj1, obj2)
    }

    @Test
    fun equals_memo_null_non_null() {
        val obj1 = Split()
        obj1.categoryId = 1
        obj1.projectId = 2
        obj1.memo = "memo N1"
        val obj2 = Split()
        obj2.categoryId = 1
        obj2.projectId = 2
        obj2.memo = "memo N1"
        Assert.assertEquals(obj1, obj2)
    }
}