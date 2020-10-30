package ru.alexeystarchikov.moneywallet.currencies

import android.content.Context
import android.content.Intent
import androidx.fragment.app.Fragment
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity

class CurrencyActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment {
        val currencyId = if (intent.extras != null) intent.extras!!.getInt(EXTRA_CURRENCY_ID) else 0
        return CurrencyFragment.newInstance(currencyId)
    }

    companion object {
        private val EXTRA_CURRENCY_ID = CurrencyActivity::class.java.name + "CURRENCY_ID"
        fun newIntent(packageContext: Context?, currencyId: Int): Intent {
            val intent = Intent(packageContext, CurrencyActivity::class.java)
            intent.putExtra(EXTRA_CURRENCY_ID, currencyId)
            return intent
        }
    }
}
