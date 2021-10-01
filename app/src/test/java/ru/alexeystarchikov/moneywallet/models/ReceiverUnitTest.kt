package ru.alexeystarchikov.moneywallet.models

import org.junit.Assert
import org.junit.Before
import org.junit.Test
import java.util.*

class ReceiverUnitTest {
    @Test
    fun equals_with_null_false() {
        val receiver = Receiver()
        Assert.assertNotEquals(null, receiver)
    }

    @Test
    fun equals_false() {
        val receiver1 = Receiver()
        receiver1.id = UUID.randomUUID()
        val receiver2 = Receiver()
        receiver2.id = UUID.randomUUID()
        Assert.assertNotEquals(receiver1, receiver2)
        Assert.assertNotEquals(receiver2, receiver1)
    }

    @Test
    fun equals_true() {
        val id = UUID.randomUUID()

        val receiver1 = Receiver()
        receiver1.id = UUID.fromString(id.toString())
        val receiver2 = Receiver()
        receiver2.id = UUID.fromString(id.toString())
        Assert.assertEquals(receiver1, receiver2)
        Assert.assertEquals(receiver2, receiver1)
    }

    @Test
    fun equals_with_self_true() {
        val receiver = Receiver()
        receiver.id = UUID.randomUUID()
        Assert.assertEquals(receiver, receiver)
    }

    private var mReceivers: MutableList<Receiver?> = ArrayList()
    private var mReceiversWithNull: MutableList<Receiver?> = ArrayList()

    @Before
    fun setup() {
        mReceivers.clear()
        var receiver = Receiver("Receiver 1")
        receiver.id = UUID.randomUUID()
        mReceivers.add(receiver)
        receiver = Receiver("Receiver 2")
        receiver.id = UUID.randomUUID()
        mReceivers.add(receiver)
        receiver = Receiver("Receiver 3")
        receiver.id = UUID.randomUUID()
        mReceivers.add(receiver)
        mReceiversWithNull.clear()
        mReceiversWithNull.add(null)
        mReceiversWithNull.addAll(mReceivers)
    }

    @Test
    fun list_contains_false() {
        Assert.assertFalse(mReceivers.contains(Receiver()))
    }

    @Test
    fun list_contains_null_false() {
        Assert.assertFalse(mReceivers.contains(null))
    }

    @Test
    fun list_contains_true() {
        val receiver = Receiver()
        receiver.id = UUID.fromString(mReceivers[1]!!.id.toString())
        Assert.assertTrue(mReceivers.contains(receiver))
    }

    @Test
    fun list_with_null_contains_false() {
        Assert.assertFalse(mReceiversWithNull.contains(Receiver()))
    }

    @Test
    fun list_with_null_contains_true() {
        val receiver = Receiver()
        receiver.id = UUID.fromString(mReceivers[0]!!.id.toString())
        Assert.assertTrue(mReceiversWithNull.contains(receiver))
    }

    @Test
    fun list_with_null_contains_null_true() {
        Assert.assertTrue(mReceiversWithNull.contains(null))
    }
}
