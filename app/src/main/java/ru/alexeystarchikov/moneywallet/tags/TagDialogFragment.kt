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
import io.reactivex.rxjava3.core.Maybe
import kotlinx.coroutines.flow.collectLatest
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.viewModels.TagEditViewModel
import ru.alexeystarchikov.moneywallet.databinding.DialogTagBinding
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import java.util.*
import javax.inject.Inject

class TagDialogFragment : DialogFragment() {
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
            binding.name.textChangesFlow(this)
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
        fun edit(fragmentManager: FragmentManager, tagId: Int = 0): Maybe<Tag> {
            return Maybe.create { source ->
                val fragment = TagDialogFragment()
                val args = Bundle()
                if (tagId > 0) {
                    args.putInt(ARG_TAG_ID, tagId)
                }
                fragment.arguments = args
                fragment.show(fragmentManager, "TagEditDialog" + Date().time)
                fragment.tagListener = { tag: Tag? ->
                    if (tag != null) {
                        source.onSuccess(tag)
                    } else {
                        source.onComplete()
                    }
                }
            }
        }
    }
}
