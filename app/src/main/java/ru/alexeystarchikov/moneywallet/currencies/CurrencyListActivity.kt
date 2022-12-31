package ru.alexeystarchikov.moneywallet.currencies

import android.os.Bundle
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.SingleFragmentActivity

@AndroidEntryPoint
class CurrencyListActivity : SingleFragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.title_activity_currencies)
    }

    override fun createFragment(): Fragment =
        CurrencyListFragment()
}
