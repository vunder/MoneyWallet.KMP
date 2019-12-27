package ru.alexeystarchikov.moneywallet.helpers;

import android.content.Context;
import android.content.Intent;

public class AppHelper {
    public static void triggerRebirth(Context context, Class<?> cls) {
        Intent i = new Intent(context, cls);
        i.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(i);
    }
}
