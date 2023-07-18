package ru.alexeystarchikov.moneywallet.accounts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountProjectionBinding

@AndroidEntryPoint
class AccountProjectionFragment: FragmentBase() {
    private var _binging: FragmentAccountProjectionBinding? = null
    private val binging get() = _binging!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binging = FragmentAccountProjectionBinding.inflate(inflater, container, false)
        return binging.root
    }
}
