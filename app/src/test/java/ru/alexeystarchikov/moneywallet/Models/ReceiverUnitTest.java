package ru.alexeystarchikov.moneywallet.Models;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class ReceiverUnitTest {

    @Test
    public void equals_with_null_false() {
        Receiver receiver = new Receiver();
        Assert.assertFalse(receiver.equals(null));
    }

    @Test
    public void equals_false() {
        Receiver receiver1 = new Receiver();
        receiver1.setId(1);
        Receiver receiver2 = new Receiver();
        receiver2.setId(2);
        Assert.assertFalse(receiver1.equals(receiver2));
        Assert.assertFalse(receiver2.equals(receiver1));
    }

    @Test
    public void equals_true() {
        Receiver receiver1 = new Receiver();
        receiver1.setId(11);
        Receiver receiver2 = new Receiver();
        receiver2.setId(11);
        Assert.assertTrue(receiver1.equals(receiver2));
        Assert.assertTrue(receiver2.equals(receiver1));
    }

    @Test
    public void equals_with_self_true() {
        Receiver receiver = new Receiver();
        receiver.setId(1);
        Assert.assertTrue(receiver.equals(receiver));
    }

    private List<Receiver> mReceivers;
    private List<Receiver> mReceiversWithNull;

    @Before
    public void Setup() {
        mReceivers = new ArrayList<>();
        Receiver receiver = new Receiver("Receiver 1");
        receiver.setId(1);
        mReceivers.add(receiver);
        receiver = new Receiver("Receiver 2");
        receiver.setId(2);
        mReceivers.add(receiver);
        receiver = new Receiver("Receiver 3");
        receiver.setId(3);
        mReceivers.add(receiver);

        mReceiversWithNull = new ArrayList<>();
        mReceiversWithNull.add(null);
        mReceiversWithNull.addAll(mReceivers);
    }

    @Test
    public void list_contains_false() {
        Assert.assertFalse(mReceivers.contains(new Receiver()));
    }

    @Test
    public void list_contains_null_false() {
        Assert.assertFalse(mReceivers.contains(null));
    }

    @Test
    public void list_contains_true() {
        Receiver receiver = new Receiver();
        receiver.setId(2);
        Assert.assertTrue(mReceivers.contains(receiver));
    }

    @Test
    public void list_with_null_contains_false() {
        Assert.assertFalse(mReceiversWithNull.contains(new Receiver()));
    }

    @Test
    public void list_with_null_contains_true() {
        Receiver receiver = new Receiver();
        receiver.setId(2);
        Assert.assertTrue(mReceiversWithNull.contains(receiver));
    }

    @Test
    public void list_with_null_contains_null_true() {
        Assert.assertTrue(mReceiversWithNull.contains(null));
    }

}
