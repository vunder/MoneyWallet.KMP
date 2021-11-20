package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import io.reactivex.rxjava3.core.Maybe
import io.reactivex.rxjava3.core.MaybeEmitter
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.annotations.Contract
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogReceiverBinding
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Receiver
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

class ReceiverDialogFragment : DialogFragment() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var eventBus: EventBus

    private var mId = emptyGuid()
    private var _binding: DialogReceiverBinding? = null
    private val binding get() = _binding!!
    private var mListener: ((Receiver?) -> Unit)? = null

    private fun setOnReceiverDialogListener(listener: ((Receiver?) -> Unit)) {
        mListener = listener
    }

    private fun raiseReceiver(receiver: Receiver?) {
        mListener?.invoke(receiver)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReceiverBinding.inflate(LayoutInflater.from(context))

        mId = arguments?.getUUID(ARG_RECEIVER_ID) ?: emptyGuid()
        if (mId.isNotEmpty()) {
            val receiver = mDatabase.receiverDao[mId]
            binding.receiverName.setText(receiver!!.name)
            binding.receiverDescription.setText(receiver.description)
        }
        lifecycleScope.launchWhenStarted {
            binding.receiverName.textChangesFlow()
                .collectLatest { _binding?.receiverName?.error = null }
        }
        val dialog = AlertDialog.Builder(requireContext())
            .setCancelable(false)
            .setPositiveButton(R.string.dialog_save, null)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setTitle(if (mId.isNotEmpty()) R.string.receiver_edit_receiver else R.string.receiver_new_receiver)
            .setView(binding.root)
            .create()
        dialog.setOnShowListener { dialogInterface: DialogInterface ->
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                raiseReceiver(null)
                dialogInterface.dismiss()
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val receiver = saveReceiver()
                if (receiver != null) {
                    raiseReceiver(receiver)
                    dialogInterface.dismiss()
                }
            }
        }
        dialog.setCanceledOnTouchOutside(false)

        return dialog
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        raiseReceiver(null)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    @Contract(pure = true)
    private fun saveReceiver(): Receiver? {
        if (binding.receiverName.text.isNullOrBlank()) {
            binding.receiverName.error = getString(R.string.receiver_name_empty_error)
            return null
        } else {
            binding.receiverName.error = null
        }
        val name = binding.receiverName.text.toString()
        val description = binding.receiverDescription.text.toString()
        val receiver = if (mId.isNotEmpty()) {
            mDatabase.receiverDao[mId]
        } else {
            Receiver(name)
        }
        receiver!!.name = name
        if (description.isNotBlank()) {
            receiver.description = description
        }
        if (mId.isNotEmpty()) {
            mDatabase.receiverDao.update(receiver)
        } else {
            mDatabase.receiverDao.add(receiver)
        }
        eventBus.publish(
            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
            DataChangeNotification("Receiver", receiver)
        )
        return receiver
    }

    companion object {
        private val ARG_RECEIVER_ID = ReceiverDialogFragment::class.java.name + ".RECEIVER_ID"

        fun edit(fragmentManager: FragmentManager?, receiverId: UUID): Maybe<Receiver> =
            Maybe.create { source: MaybeEmitter<Receiver> ->
                ReceiverDialogFragment().apply {
                    arguments = Bundle().apply {
                        putUUID(ARG_RECEIVER_ID, receiverId)
                    }
                    setOnReceiverDialogListener { receiver: Receiver? ->
                        if (receiver != null) {
                            source.onSuccess(receiver)
                        } else {
                            source.onComplete()
                        }
                    }
                    show(fragmentManager!!, "ReceiverEditDialog")
                }
            }
    }
}
