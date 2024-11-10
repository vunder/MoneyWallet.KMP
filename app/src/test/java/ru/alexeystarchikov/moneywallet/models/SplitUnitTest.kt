package ru.alexeystarchikov.moneywallet.models

import com.benasher44.uuid.Uuid
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class SplitUnitTest {
    @Test
    fun not_equals_project_with_null() {
        val id1 = Uuid.randomUUID()
        val obj1 = Split()
        obj1.categoryId = Uuid.fromString(id1.toString())
        obj1.amount = BigDecimal.TEN
        val obj2 = Split()
        obj2.categoryId = Uuid.fromString(id1.toString())
        obj2.projectId = Uuid.randomUUID()
        obj2.amount = BigDecimal.TEN
        Assertions.assertNotEquals(obj1, obj2)
    }

    @Test
    fun not_equals_project() {
        val id1 = Uuid.randomUUID()

        val obj1 = Split()
        obj1.categoryId = Uuid.fromString(id1.toString())
        obj1.projectId = Uuid.randomUUID()
        obj1.amount = BigDecimal.TEN
        obj1.memo = "foo"
        val obj2 = Split()
        obj2.categoryId = Uuid.fromString(id1.toString())
        obj2.projectId = Uuid.randomUUID()
        obj2.amount = BigDecimal.TEN
        obj2.memo = "foo"
        Assertions.assertNotEquals(obj1, obj2)
    }

    @Test
    fun not_equals_memo_null_and_non_null() {
        val id1 = Uuid.randomUUID()
        val id2 = Uuid.randomUUID()

        val obj1 = Split()
        obj1.categoryId = Uuid.fromString(id1.toString())
        obj1.projectId = Uuid.fromString(id2.toString())
        obj1.amount = BigDecimal.TEN
        val obj2 = Split()
        obj2.categoryId = Uuid.fromString(id1.toString())
        obj2.projectId = Uuid.fromString(id2.toString())
        obj2.amount = BigDecimal.TEN
        obj2.memo = "fff"
        Assertions.assertNotEquals(obj1, obj2)
    }

    @Test
    fun not_equals_memo() {
        val id1 = Uuid.randomUUID()
        val id2 = Uuid.randomUUID()

        val obj1 = Split()
        obj1.categoryId = Uuid.fromString(id1.toString())
        obj1.projectId = Uuid.fromString(id2.toString())
        obj1.memo = "a b c"
        val obj2 = Split()
        obj2.categoryId = Uuid.fromString(id1.toString())
        obj2.projectId = Uuid.fromString(id2.toString())
        obj2.memo = "fff"
        Assertions.assertNotEquals(obj1, obj2)
    }

    @Test
    fun equals_memo_null() {
        val id1 = Uuid.randomUUID()
        val id2 = Uuid.randomUUID()

        val obj1 = Split()
        obj1.categoryId = Uuid.fromString(id1.toString())
        obj1.projectId = Uuid.fromString(id2.toString())
        val obj2 = Split()
        obj2.categoryId = Uuid.fromString(id1.toString())
        obj2.projectId = Uuid.fromString(id2.toString())
        Assertions.assertEquals(obj1, obj2)
    }

    @Test
    fun equals_memo_null_non_null() {
        val id1 = Uuid.randomUUID()
        val id2 = Uuid.randomUUID()

        val obj1 = Split()
        obj1.categoryId = Uuid.fromString(id1.toString())
        obj1.projectId = Uuid.fromString(id2.toString())
        obj1.memo = "memo N1"
        val obj2 = Split()
        obj2.categoryId = Uuid.fromString(id1.toString())
        obj2.projectId = Uuid.fromString(id2.toString())
        obj2.memo = "memo N1"
        Assertions.assertEquals(obj1, obj2)
    }
}
