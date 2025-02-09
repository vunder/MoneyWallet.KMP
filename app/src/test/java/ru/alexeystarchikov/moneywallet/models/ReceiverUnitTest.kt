package ru.alexeystarchikov.moneywallet.models

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
class ReceiverUnitTest {
    @Test
    fun equals_with_null_false() {
        val receiver = Receiver()
        Assertions.assertNotEquals(null, receiver)
    }

    @Test
    fun equals_false() {
        val receiver1 = Receiver()
        receiver1.id = Uuid.new()
        val receiver2 = Receiver()
        receiver2.id = Uuid.new()
        Assertions.assertNotEquals(receiver1, receiver2)
        Assertions.assertNotEquals(receiver2, receiver1)
    }

    @Test
    fun equals_true() {
        val id = Uuid.new()

        val receiver1 = Receiver()
        receiver1.id = id
        val receiver2 = Receiver()
        receiver2.id = id
        Assertions.assertEquals(receiver1, receiver2)
        Assertions.assertEquals(receiver2, receiver1)
    }

    @Test
    fun equals_with_self_true() {
        val receiver = Receiver()
        receiver.id = Uuid.new()
        Assertions.assertEquals(receiver, receiver)
    }

    private var mReceivers: MutableList<Receiver?> = ArrayList()
    private var mReceiversWithNull: MutableList<Receiver?> = ArrayList()

    @BeforeEach
    fun setup() {
        mReceivers.clear()
        var receiver = Receiver("Receiver 1")
        receiver.id = Uuid.new()
        mReceivers.add(receiver)
        receiver = Receiver("Receiver 2")
        receiver.id = Uuid.new()
        mReceivers.add(receiver)
        receiver = Receiver("Receiver 3")
        receiver.id = Uuid.new()
        mReceivers.add(receiver)
        mReceiversWithNull.clear()
        mReceiversWithNull.add(null)
        mReceiversWithNull.addAll(mReceivers)
    }

    @Test
    fun list_contains_false() {
        Assertions.assertFalse(mReceivers.contains(Receiver()))
    }

    @Test
    fun list_contains_null_false() {
        Assertions.assertFalse(mReceivers.contains(null))
    }

    @Test
    fun list_contains_true() {
        val receiver = Receiver()
        receiver.id = mReceivers[1]!!.id
        Assertions.assertTrue(mReceivers.contains(receiver))
    }

    @Test
    fun list_with_null_contains_false() {
        Assertions.assertFalse(mReceiversWithNull.contains(Receiver()))
    }

    @Test
    fun list_with_null_contains_true() {
        val receiver = Receiver()
        receiver.id = Uuid.parse(mReceivers[0]!!.id.toString())
        Assertions.assertTrue(mReceiversWithNull.contains(receiver))
    }

    @Test
    fun list_with_null_contains_null_true() {
        Assertions.assertTrue(mReceiversWithNull.contains(null))
    }
}
