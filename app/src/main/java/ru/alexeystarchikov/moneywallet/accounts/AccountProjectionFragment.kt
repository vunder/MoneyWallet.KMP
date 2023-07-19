package ru.alexeystarchikov.moneywallet.accounts

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.activityViewModels
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.databinding.FragmentAccountProjectionBinding

@AndroidEntryPoint
class AccountProjectionFragment: FragmentBase() {
    private var _binging: FragmentAccountProjectionBinding? = null
    private val binging get() = _binging!!

    private val viewModel by activityViewModels<AccountProjectionViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binging = FragmentAccountProjectionBinding.inflate(inflater, container, false)
        binging.projectionSlider.setLabelFormatter {
            val length = it.toInt()
            if (length < 11) "${length + 1} month(s)" else "${length - 10} year(s)"
        }
        return binging.root
    }
}
