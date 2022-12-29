package ru.alexeystarchikov.moneywallet.budgets

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import java.util.*

@AndroidEntryPoint
class BudgetDetailsActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment {
        val budgetId = intent?.extras?.getUUID(EXTRA_BUDGET_ID) ?: emptyGuid()
        return BudgetDetailsFragment.newInstance(budgetId)
    }

    companion object {
        private val EXTRA_BUDGET_ID = BudgetDetailsActivity::class.java.name + "BUDGET_ID"

        fun newIntent(packageContext: Context, budgetId: UUID): Intent {
            val intent = Intent(packageContext, BudgetDetailsActivity::class.java)
            intent.putUUID(EXTRA_BUDGET_ID, budgetId)
            return intent
        }
    }
}
