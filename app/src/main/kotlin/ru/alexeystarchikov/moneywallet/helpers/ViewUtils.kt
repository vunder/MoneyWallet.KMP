package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.res.Resources
import android.util.TypedValue

fun getPixels(dipValue: Int, context: Context): Int =
        context.getPixels(dipValue)

fun Context.getPixels(dipValue: Int): Int {
    val r: Resources = this.resources
    return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dipValue.toFloat(),
            r.displayMetrics
    ).toInt()
}
