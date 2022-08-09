package ru.alexeystarchikov.moneywallet.helpers

import android.content.Context
import android.content.res.Resources
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.TextView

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

/**
 * Set search inout font color according to current theme
 */
fun Context.changeSearchViewTextColor(view: View?) {
    if (view != null) {
        if (view is TextView) {
            val themeArray =
                this.theme.obtainStyledAttributes(intArrayOf(android.R.attr.textColorPrimaryInverse))
            try {
                val index = 0
                val defaultColourValue = 0
                val editTextColour = themeArray.getColor(index, defaultColourValue)
                view.setTextColor(editTextColour)
            } finally {
                themeArray.recycle()
            }
        } else if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                changeSearchViewTextColor(view.getChildAt(i))
            }
        }
    }
}
