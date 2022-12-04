package ru.alexeystarchikov.moneywallet.recyclerView.dashboard

import android.animation.ValueAnimator
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.models.Currency
import java.math.BigDecimal

open class TileHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    fun bind(title: String, oldValue: BigDecimal, newValue: BigDecimal, currency: Currency) {
        if (title.isNotBlank()) {
            itemView.findViewById<TextView>(R.id.title).text = title
        }

        val interpolator = DecelerateInterpolator()
        val animator = ValueAnimator.ofFloat(oldValue.toFloat(), newValue.toFloat())
        animator.duration = 500
        animator.interpolator = interpolator
        val textView = itemView.findViewById<TextView>(R.id.value)
        animator.addUpdateListener { valueAnimator: ValueAnimator ->
            val f = valueAnimator.animatedValue as Float
            if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f))
                textView.text = currency.amountToText(BigDecimal.valueOf(f.toDouble()))
        }
        animator.start()

//        itemView.findViewById<TextView>(R.id.value).text = value
    }
}
