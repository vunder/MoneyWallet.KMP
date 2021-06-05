package ru.alexeystarchikov.moneywallet.budgets

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity

class BudgetDetailsActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment {
        val budgetId = intent?.extras?.getInt(EXTRA_BUDGET_ID) ?: 0
        return BudgetDetailsFragment.newInstance(budgetId)
    }

    companion object {
        private val EXTRA_BUDGET_ID = BudgetDetailsActivity::class.java.name + "BUDGET_ID"
        fun newIntent(packageContext: Context?, budgetId: Int): Intent {
            val intent = Intent(packageContext, BudgetDetailsActivity::class.java)
            intent.putExtra(EXTRA_BUDGET_ID, budgetId)
            return intent
        }
    }
}
