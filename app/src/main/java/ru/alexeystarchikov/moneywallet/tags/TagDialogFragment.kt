package ru.alexeystarchikov.moneywallet.tags

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogTagBinding
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import ru.alexeystarchikov.moneywallet.viewModels.TagEditViewModel
import java.util.*

@AndroidEntryPoint
class TagDialogFragment : DialogFragment() {
    private var tagListener: ((Tag?) -> Unit)? = null
    private val viewModel: TagEditViewModel by activityViewModels()

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogTagBinding.inflate(layoutInflater)

        val id = arguments?.getUUID(ARG_TAG_ID) ?: emptyGuid()

        val dialog: AlertDialog = AlertDialog.Builder(requireContext())
            .setCancelable(false)
            .setPositiveButton(R.string.dialog_save, null)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setTitle(if (id.isNotEmpty()) R.string.tag_edit else R.string.tag_new)
            .setView(binding.root)
            .create()

        viewModel.edit(id)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    binding.name.textChangesFlow()
                        .collectLatest { viewModel.setTagName(it) }
                }
                launch {
                    viewModel.tagData.collect {
                        binding.name.setText(it?.name)
                    }
                }
            }
        }

        dialog.setOnShowListener { dialogInterface: DialogInterface ->
            lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.RESUMED) {
                    launch {
                        viewModel.canSave.collect {
                            dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = it
                        }
                    }
                }
            }
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                dialogInterface.dismiss()
                tagListener?.invoke(null)
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (viewModel.save()) {
                    dialogInterface.dismiss()
                    tagListener?.invoke(viewModel.tagData.value)
                }
            }
        }
        dialog.setCanceledOnTouchOutside(false)

        return dialog
    }

    companion object {
        private val ARG_TAG_ID = TagDialogFragment::class.java.name + ".TAG_ID"

        fun edit(fragmentManager: FragmentManager, tagId: UUID = emptyGuid()): Flow<Tag> {
            val channel = Channel<Tag>()
            val fragment = TagDialogFragment()
            fragment.arguments = Bundle().apply {
                if (tagId.isNotEmpty()) {
                    putUUID(ARG_TAG_ID, tagId)
                }
            }
            fragment.show(fragmentManager, "TagEditDialog" + Date().time)
            fragment.tagListener = { tag: Tag? ->
                if (tag != null) {
                    channel.trySend(tag)
                }
                channel.close()
            }

            return channel.receiveAsFlow()
        }
    }
}
