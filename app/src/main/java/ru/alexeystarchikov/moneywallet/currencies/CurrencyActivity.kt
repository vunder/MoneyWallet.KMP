package ru.alexeystarchikov.moneywallet.currencies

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
class CurrencyActivity : SingleFragmentActivity() {
    override fun createFragment(): Fragment {
        val currencyId = intent?.extras?.getUUID(EXTRA_CURRENCY_ID) ?: emptyGuid()
        return CurrencyFragment.newInstance(currencyId)
    }

    companion object {
        private val EXTRA_CURRENCY_ID = CurrencyActivity::class.java.name + "CURRENCY_ID"

        fun newIntent(packageContext: Context, currencyId: UUID): Intent {
            val intent = Intent(packageContext, CurrencyActivity::class.java)
            intent.putUUID(EXTRA_CURRENCY_ID, currencyId)
            return intent
        }
    }
}
