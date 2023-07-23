package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.util.TypedValue
import androidx.core.app.ActivityCompat
import ru.alexeystarchikov.moneywallet.R

fun Context.isPermissionGranted(permission: String): Boolean =
    ActivityCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

val Context.systemPrimaryColor: Int
    get() {
        val typedValue = TypedValue()
        val typedArray = obtainStyledAttributes(
            typedValue.data,
            intArrayOf(R.attr.colorPrimary)
        )
        val color = typedArray.getColor(0, 0)
        val alphaColor =
            Color.argb(30, Color.red(color), Color.green(color), Color.blue(color))
        typedArray.recycle()

        return alphaColor
    }
