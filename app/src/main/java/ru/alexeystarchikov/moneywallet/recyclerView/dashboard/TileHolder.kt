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
    private val mTitleView = itemView.findViewById<TextView>(R.id.title)
    private val mValueView = itemView.findViewById<TextView>(R.id.value)

    fun bind(title: String, oldValue: BigDecimal, newValue: BigDecimal, currency: Currency) {
        if (title.isNotBlank()) {
            mTitleView.text = title
        }

        val interpolator = DecelerateInterpolator()
        val animator = ValueAnimator.ofFloat(oldValue.toFloat(), newValue.toFloat())
        animator.duration = 500
        animator.interpolator = interpolator
        animator.addUpdateListener { valueAnimator: ValueAnimator ->
            val f = valueAnimator.animatedValue as Float
            if (!java.lang.Float.isInfinite(f) && !java.lang.Float.isNaN(f))
                mValueView.text = currency.amountToText(BigDecimal.valueOf(f.toDouble()))
        }
        animator.start()

//        itemView.findViewById<TextView>(R.id.value).text = value
    }
}
