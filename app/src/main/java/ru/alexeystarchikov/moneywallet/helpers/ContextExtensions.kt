package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Color
import android.util.TypedValue
import androidx.core.app.ActivityCompat
import ru.alexeystarchikov.moneywallet.R

fun Context.isPermissionGranted(permission: String): Boolean =
    ActivityCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

/**
 * Returns system primary color with alpha value
 */
val Context.systemPrimaryColor: Int
    get() {
        val color = getResourceColor(R.attr.colorPrimary)
        val alphaColor = Color.argb(30, Color.red(color), Color.green(color), Color.blue(color))

        return alphaColor
    }

/**
 * Returns color of the @param resId resource
 * Or -1 if color/resource was not found
 */
fun Context.getResourceColor(resId: Int): Int {
    val typedValue = TypedValue()
    val typedArray = obtainStyledAttributes(typedValue.data, intArrayOf(resId))
    val color = typedArray.getColor(0, -1)
    typedArray.recycle()

    return color
}
