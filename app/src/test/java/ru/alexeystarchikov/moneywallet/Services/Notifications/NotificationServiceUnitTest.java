package ru.alexeystarchikov.moneywallet.Services.Notifications;

import android.content.Context;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import java.io.File;

import static org.mockito.Mockito.mock;

public class NotificationServiceUnitTest {

    private Context mContext;

    @Before
    public void setup() {
        File file = mock(File.class);
        Mockito.when(file.getPath()).thenReturn("");
        mContext = mock(Context.class);
        Mockito.when(mContext.getFilesDir()).thenReturn(file);
    }

    @Test
    public void shouldRaiseThreeTimes() {
        NotificationService service = new NotificationService(mContext);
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
        Assert.assertEquals(2, count[0]);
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
        Assert.assertEquals(2, count[0]);
    }

}
