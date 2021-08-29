package ru.alexeystarchikov.moneywallet.Reports

import android.annotation.SuppressLint
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.databinding.ReportItemMenuBinding

class ReportMenuBottomSheetFragment(
    private val presenter: ReportPresenter
) : BottomSheetDialogFragment() {
    var onDelete: ((ReportPresenter) -> Unit)? = null

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        BottomSheetDialog(requireContext(), theme)

    @SuppressLint("SetTextI18n")
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = ReportItemMenuBinding.inflate(inflater, container, false)

        binding.name.text = presenter.Name
        binding.delete.setOnClickListener { invoke(onDelete) }

        return binding.root
    }

    private fun invoke(function: ((ReportPresenter) -> Unit)?) {
        lifecycleScope.launch {
            delay(200)
            function?.invoke(presenter)
            dismissAllowingStateLoss()
        }
    }

    companion object {
        fun newInstance(presenter: ReportPresenter) = ReportMenuBottomSheetFragment(presenter)
    }
}
