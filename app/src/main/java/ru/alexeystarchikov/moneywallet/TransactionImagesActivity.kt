package ru.alexeystarchikov.moneywallet

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class TransactionImagesActivity : SingleFragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTitle(R.string.transaction_editor_images)
    }

    override fun createFragment(): Fragment {
        return TransactionImagesFragment.newInstance()
    }

    companion object {
        fun newIntent(packageContext: Context): Intent {
            return Intent(packageContext, TransactionImagesActivity::class.java)
        }
    }
}
