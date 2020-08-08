package ru.alexeystarchikov.moneywallet

import android.os.Bundle
import androidx.fragment.app.Fragment

class CurrencyListActivity : SingleFragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.title_activity_currencies)
    }

    override fun createFragment(): Fragment {
        return CurrencyListFragment()
    }
}