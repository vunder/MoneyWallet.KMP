package ru.alexeystarchikov.moneywallet.tags

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogTagBinding
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import ru.alexeystarchikov.moneywallet.viewModels.TagEditViewModel
import java.util.*
import javax.inject.Inject

class TagDialogFragment private constructor() : DialogFragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var tagListener: ((Tag?) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogTagBinding.inflate(LayoutInflater.from(context))

        val id = arguments?.getInt(ARG_TAG_ID, 0) ?: 0

        val dialog: AlertDialog = AlertDialog.Builder(requireContext())
            .setCancelable(false)
            .setPositiveButton(R.string.dialog_save, null)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setTitle(if (id > 0) R.string.tag_edit else R.string.tag_new)
            .setView(binding.root)
            .create()

        val viewModel = ViewModelProvider(
            requireActivity(),
            viewModelFactory
        )[TagEditViewModel::class.java].apply {
            edit(id)
            tagData.observe(requireActivity()) {
                binding.name.setText(it?.name)
            }
        }

        lifecycleScope.launchWhenStarted {
            binding.name.textChangesFlow()
                .collectLatest { viewModel.setTagName(it) }
        }

        dialog.setOnShowListener { dialogInterface: DialogInterface ->
            viewModel.canSave.observe(requireActivity()) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.isEnabled = it
            }
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                dialogInterface.dismiss()
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (viewModel.save())
                    dialogInterface.dismiss()
            }
        }
        dialog.setCanceledOnTouchOutside(false)

        return dialog
    }

    companion object {
        private val ARG_TAG_ID = TagDialogFragment::class.java.name + ".TAG_ID"

        @JvmStatic
        fun edit(fragmentManager: FragmentManager, tagId: Int = 0): Flow<Tag> {
            val channel = Channel<Tag>()
            val fragment = TagDialogFragment()
            val args = Bundle()
            if (tagId > 0) {
                args.putInt(ARG_TAG_ID, tagId)
            }
            fragment.arguments = args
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
