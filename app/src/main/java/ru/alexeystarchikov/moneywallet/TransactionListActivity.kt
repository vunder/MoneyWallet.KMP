package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.models.ReviewType

@AndroidEntryPoint
class TransactionListActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment {
        val reviewType = ReviewType.values()[intent?.extras?.getInt(EXTRA_REVIEW_TYPE) ?: ReviewType.MonthExpense.ordinal]
        return TransactionListFragment.newInstance(reviewType)
    }

    companion object {
        private val EXTRA_REVIEW_TYPE = TransactionListActivity::class.java.name + ".REVIEW_TYPE"

        fun newIntent(packageContext: Context?, reviewType: ReviewType): Intent {
            val intent = Intent(packageContext, TransactionListActivity::class.java)
            intent.putExtra(EXTRA_REVIEW_TYPE, reviewType.ordinal)
            return intent
        }
    }
}
