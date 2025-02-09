package ru.alexeystarchikov.moneywallet.models

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.helpers.new
import java.math.BigDecimal
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class SplitUnitTest {
    @Test
    fun not_equals_project_with_null() {
        val id1 = Uuid.new()
        val obj1 = Split()
        obj1.categoryId = id1
        obj1.amount = BigDecimal.TEN
        val obj2 = Split()
        obj2.categoryId = id1
        obj2.projectId = Uuid.new()
        obj2.amount = BigDecimal.TEN
        Assertions.assertNotEquals(obj1, obj2)
    }

    @Test
    fun not_equals_project() {
        val id1 = Uuid.new()

        val obj1 = Split()
        obj1.categoryId = id1
        obj1.projectId = Uuid.new()
        obj1.amount = BigDecimal.TEN
        obj1.memo = "foo"
        val obj2 = Split()
        obj2.categoryId = id1
        obj2.projectId = Uuid.new()
        obj2.amount = BigDecimal.TEN
        obj2.memo = "foo"
        Assertions.assertNotEquals(obj1, obj2)
    }

    @Test
    fun not_equals_memo_null_and_non_null() {
        val id1 = Uuid.new()
        val id2 = Uuid.new()

        val obj1 = Split()
        obj1.categoryId = id1
        obj1.projectId = id2
        obj1.amount = BigDecimal.TEN
        val obj2 = Split()
        obj2.categoryId = id1
        obj2.projectId = id2
        obj2.amount = BigDecimal.TEN
        obj2.memo = "fff"
        Assertions.assertNotEquals(obj1, obj2)
    }

    @Test
    fun not_equals_memo() {
        val id1 = Uuid.new()
        val id2 = Uuid.new()

        val obj1 = Split()
        obj1.categoryId = id1
        obj1.projectId = id2
        obj1.memo = "a b c"
        val obj2 = Split()
        obj2.categoryId = id1
        obj2.projectId = id2
        obj2.memo = "fff"
        Assertions.assertNotEquals(obj1, obj2)
    }

    @Test
    fun equals_memo_null() {
        val id1 = Uuid.new()
        val id2 = Uuid.new()

        val obj1 = Split()
        obj1.categoryId = id1
        obj1.projectId = id2
        val obj2 = Split()
        obj2.categoryId = id1
        obj2.projectId = id2
        Assertions.assertEquals(obj1, obj2)
    }

    @Test
    fun equals_memo_null_non_null() {
        val id1 = Uuid.new()
        val id2 = Uuid.new()

        val obj1 = Split()
        obj1.categoryId = id1
        obj1.projectId = id2
        obj1.memo = "memo N1"
        val obj2 = Split()
        obj2.categoryId = id1
        obj2.projectId = id2
        obj2.memo = "memo N1"
        Assertions.assertEquals(obj1, obj2)
    }
}
