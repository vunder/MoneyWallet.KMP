package ru.alexeystarchikov.moneywallet.models

import org.junit.jupiter.api.*
import java.math.BigDecimal
import java.util.*

class SplitUnitTest {
    @Test
    fun not_equals_project_with_null() {
        val id1 = UUID.randomUUID()
        val obj1 = Split()
        obj1.categoryId = UUID.fromString(id1.toString())
        obj1.amount = BigDecimal.TEN
        val obj2 = Split()
        obj2.categoryId = UUID.fromString(id1.toString())
        obj2.projectId = UUID.randomUUID()
        obj2.amount = BigDecimal.TEN
        Assertions.assertNotEquals(obj1, obj2)
    }

    @Test
    fun not_equals_project() {
        val id1 = UUID.randomUUID()

        val obj1 = Split()
        obj1.categoryId = UUID.fromString(id1.toString())
        obj1.projectId = UUID.randomUUID()
        obj1.amount = BigDecimal.TEN
        obj1.memo = "foo"
        val obj2 = Split()
        obj2.categoryId = UUID.fromString(id1.toString())
        obj2.projectId = UUID.randomUUID()
        obj2.amount = BigDecimal.TEN
        obj2.memo = "foo"
        Assertions.assertNotEquals(obj1, obj2)
    }

    @Test
    fun not_equals_memo_null_and_non_null() {
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()

        val obj1 = Split()
        obj1.categoryId = UUID.fromString(id1.toString())
        obj1.projectId = UUID.fromString(id2.toString())
        obj1.amount = BigDecimal.TEN
        val obj2 = Split()
        obj2.categoryId = UUID.fromString(id1.toString())
        obj2.projectId = UUID.fromString(id2.toString())
        obj2.amount = BigDecimal.TEN
        obj2.memo = "fff"
        Assertions.assertNotEquals(obj1, obj2)
    }

    @Test
    fun not_equals_memo() {
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()

        val obj1 = Split()
        obj1.categoryId = UUID.fromString(id1.toString())
        obj1.projectId = UUID.fromString(id2.toString())
        obj1.memo = "a b c"
        val obj2 = Split()
        obj2.categoryId = UUID.fromString(id1.toString())
        obj2.projectId = UUID.fromString(id2.toString())
        obj2.memo = "fff"
        Assertions.assertNotEquals(obj1, obj2)
    }

    @Test
    fun equals_memo_null() {
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()

        val obj1 = Split()
        obj1.categoryId = UUID.fromString(id1.toString())
        obj1.projectId = UUID.fromString(id2.toString())
        val obj2 = Split()
        obj2.categoryId = UUID.fromString(id1.toString())
        obj2.projectId = UUID.fromString(id2.toString())
        Assertions.assertEquals(obj1, obj2)
    }

    @Test
    fun equals_memo_null_non_null() {
        val id1 = UUID.randomUUID()
        val id2 = UUID.randomUUID()

        val obj1 = Split()
        obj1.categoryId = UUID.fromString(id1.toString())
        obj1.projectId = UUID.fromString(id2.toString())
        obj1.memo = "memo N1"
        val obj2 = Split()
        obj2.categoryId = UUID.fromString(id1.toString())
        obj2.projectId = UUID.fromString(id2.toString())
        obj2.memo = "memo N1"
        Assertions.assertEquals(obj1, obj2)
    }
}
