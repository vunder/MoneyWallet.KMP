package ru.alexeystarchikov.moneywallet.tags

import android.app.AlertDialog
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import io.reactivex.Maybe
import ru.alexeystarchikov.moneywallet.Dialogs.ReceiverDialogFragment
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogTagBinding
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.models.Tag
import java.util.*

class TagDialogFragment : DialogFragment() {
    private var tagListener: ((Tag?) -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogTagBinding.inflate(LayoutInflater.from(context))

        val id = arguments?.getInt(ARG_TAG_ID, 0) ?: 0

        val dialog: AlertDialog = AlertDialog.Builder(context)
                .setCancelable(false)
//                .setOnCancelListener { dialogInterface: DialogInterface? -> raiseReceiver(null) }
                .setPositiveButton(R.string.dialog_save, null)
                .setNegativeButton(R.string.dialog_cancel, null)
                .setTitle(if (id > 0) R.string.receiver_edit_receiver else R.string.receiver_new_receiver)
                .setView(view)
                .create()

        dialog.setOnShowListener { dialogInterface: DialogInterface ->
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener { v: View? ->
//                raiseReceiver(null)
                dialogInterface.dismiss()
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { v: View? ->
//                val receiver: Receiver = saveReceiver()
//                if (receiver != null) {
//                    raiseReceiver(receiver)
//                    dialogInterface.dismiss()
//                }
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