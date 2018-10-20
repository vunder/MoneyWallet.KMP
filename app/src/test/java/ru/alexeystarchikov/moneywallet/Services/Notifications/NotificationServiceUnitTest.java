package ru.alexeystarchikov.moneywallet.Services.Notifications;

import org.junit.Assert;
import org.junit.Test;

public class NotificationServiceUnitTest {

    @Test
    public void shouldRaiseThreeTimes() {
        NotificationService service = new NotificationService(null);
        final int[] count = {0};
        service.queue().subscribe(o -> ++count[0]);
        service.handle(null, null);
        service.handle(null, null);
        service.handle(null, null);
        Assert.assertEquals(3, count[0]);
    }

    @Test
    public void shouldRaiseTwoTimes() {
        NotificationService service = new NotificationService(null);
        final int[] count = {0};
        service.handle(null, null);
        service.queue().subscribe(o -> ++count[0]);
        service.handle(null, null);
        service.handle(null, null);
        Assert.assertEquals(3, count[0]);
    }

    @Test
    public void shouldRaiseTwoTimes1() {
        NotificationService service = new NotificationService(null);
        final int[] count = {0};
        service.handle(null, null);
        service.handle(null, null);
        service.queue().subscribe(o -> ++count[0]);
        service.handle(null, null);
        service.handle(null, null);
        Assert.assertEquals(3, count[0]);
    }

}
