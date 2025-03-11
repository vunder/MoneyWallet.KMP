package ru.alexeystarchikov.moneywallet.models

import ru.alexeystarchikov.moneywallet.helpers.new
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class ReceiverUnitTest {
    @Test
    fun equals_with_null_false() {
        val receiver = Receiver()
        assertNotEquals(null as Receiver?, receiver)
    }

    @Test
    fun equals_false() {
        val receiver1 = Receiver()
        receiver1.id = Uuid.new()
        val receiver2 = Receiver()
        receiver2.id = Uuid.new()
        assertNotEquals(receiver1, receiver2)
        assertNotEquals(receiver2, receiver1)
    }

    @Test
    fun equals_true() {
        val id = Uuid.new()

        val receiver1 = Receiver()
        receiver1.id = id
        val receiver2 = Receiver()
        receiver2.id = id
        assertEquals(receiver1, receiver2)
        assertEquals(receiver2, receiver1)
    }

    @Test
    fun equals_with_self_true() {
        val receiver = Receiver()
        receiver.id = Uuid.new()
        assertEquals(receiver, receiver)
    }

    private var mReceivers: MutableList<Receiver?> = ArrayList()
    private var mReceiversWithNull: MutableList<Receiver?> = ArrayList()

    @BeforeTest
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
        assertFalse(mReceivers.contains(Receiver()))
    }

    @Test
    fun list_contains_null_false() {
        assertFalse(mReceivers.contains(null))
    }

    @Test
    fun list_contains_true() {
        val receiver = Receiver()
        receiver.id = mReceivers[1]!!.id
        assertTrue(mReceivers.contains(receiver))
    }

    @Test
    fun list_with_null_contains_false() {
        assertFalse(mReceiversWithNull.contains(Receiver()))
    }

    @Test
    fun list_with_null_contains_true() {
        val receiver = Receiver()
        receiver.id = Uuid.parse(mReceivers[0]!!.id.toString())
        assertTrue(mReceiversWithNull.contains(receiver))
    }

    @Test
    fun list_with_null_contains_null_true() {
        assertTrue(mReceiversWithNull.contains(null))
    }
}
