package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.models.ReviewType
import ru.alexeystarchikov.moneywallet.transactions.presentation.TransactionsScreen

@AndroidEntryPoint
class TransactionListActivity : ComposableActivityBase() {
    @Composable
    override fun ScreenContent() {
        val reviewType = remember {
            ReviewType.entries[intent?.extras?.getInt(EXTRA_REVIEW_TYPE)
                ?: ReviewType.MonthExpense.ordinal]
        }
        TransactionsScreen(
            reviewType = reviewType,
            onNavigateBack = { onBackPressedDispatcher.onBackPressed() }
        )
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

//@AndroidEntryPoint
//class TransactionListActivity : SingleFragmentActivity() {
//    override fun createFragment(): Fragment {
//        val reviewType = ReviewType.entries[intent?.extras?.getInt(EXTRA_REVIEW_TYPE) ?: ReviewType.MonthExpense.ordinal]
//        return TransactionListFragment.newInstance(reviewType)
//    }
//
//    companion object {
//        private val EXTRA_REVIEW_TYPE = TransactionListActivity::class.java.name + ".REVIEW_TYPE"
//
//        fun newIntent(packageContext: Context?, reviewType: ReviewType): Intent {
//            val intent = Intent(packageContext, TransactionListActivity::class.java)
//            intent.putExtra(EXTRA_REVIEW_TYPE, reviewType.ordinal)
//            return intent
//        }
//    }
//}
