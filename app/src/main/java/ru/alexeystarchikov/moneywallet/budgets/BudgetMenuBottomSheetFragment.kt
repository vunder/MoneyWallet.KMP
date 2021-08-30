package ru.alexeystarchikov.moneywallet.budgets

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
import ru.alexeystarchikov.moneywallet.databinding.BudgetItemMenuBinding
import ru.alexeystarchikov.moneywallet.models.Budget

class BudgetMenuBottomSheetFragment private constructor(
    private val budget: Budget
): BottomSheetDialogFragment() {
    var onEdit: ((Budget) -> Unit)? = null
    var onDelete: ((Budget) -> Unit)? = null

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        BottomSheetDialog(requireContext(), theme)

    @SuppressLint("SetTextI18n")
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = BudgetItemMenuBinding.inflate(inflater, container, false)

        binding.accountName.text = budget.name
        binding.edit.setOnClickListener {
            lifecycleScope.launch {
                delay(200)
                onEdit?.invoke(budget)
                dismissAllowingStateLoss()
            }
        }
        binding.delete.setOnClickListener {
            lifecycleScope.launch {
                delay(200)
                onDelete?.invoke(budget)
                dismissAllowingStateLoss()
            }
        }

        return binding.root
    }

    companion object {
        fun newInstance(budget: Budget) = BudgetMenuBottomSheetFragment(budget)
    }
}
