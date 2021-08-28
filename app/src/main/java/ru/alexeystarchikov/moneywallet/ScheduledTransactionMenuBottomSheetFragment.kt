package ru.alexeystarchikov.moneywallet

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
import ru.alexeystarchikov.moneywallet.dao.pojo.ScheduledTransactionDetails
import ru.alexeystarchikov.moneywallet.databinding.ScheduledTransactionItemMenuBinding

class ScheduledTransactionMenuBottomSheetFragment private constructor(
    private val transaction: ScheduledTransactionDetails
) : BottomSheetDialogFragment() {
    var onEdit: ((ScheduledTransactionDetails) -> Unit)? = null
    var onExecute: ((ScheduledTransactionDetails) -> Unit)? = null
    var onEditAndExecute: ((ScheduledTransactionDetails) -> Unit)? = null
    var onSkip: ((ScheduledTransactionDetails) -> Unit)? = null
    var onPostpone: ((ScheduledTransactionDetails) -> Unit)? = null
    var onDelete: ((ScheduledTransactionDetails) -> Unit)? = null
    var onDuplicate: ((ScheduledTransactionDetails) -> Unit)? = null

    override fun getTheme(): Int = R.style.BottomSheetDialogTheme

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
        BottomSheetDialog(requireContext(), theme)

    @SuppressLint("SetTextI18n")
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = ScheduledTransactionItemMenuBinding.inflate(inflater, container, false)

        binding.edit.setOnClickListener { execute(onEdit) }
        binding.execute.setOnClickListener { execute(onExecute) }
        binding.editAndExecute.setOnClickListener { execute(onEditAndExecute) }
        binding.skip.setOnClickListener { execute(onSkip) }
        binding.postpone.setOnClickListener { execute(onPostpone) }
        binding.delete.setOnClickListener { execute(onDelete) }
        binding.duplicate.setOnClickListener { execute(onDuplicate) }

        return binding.root
    }

    private fun execute(function: ((ScheduledTransactionDetails) -> Unit)?) {
        lifecycleScope.launch {
            delay(200)
            function?.invoke(transaction)
            dismissAllowingStateLoss()
        }
    }

    companion object {
        fun newInstance(transaction: ScheduledTransactionDetails) =
            ScheduledTransactionMenuBottomSheetFragment(transaction)
    }
}
