package ru.alexeystarchikov.moneywallet.preferences

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import ru.alexeystarchikov.moneywallet.FragmentBase
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.FragmentShortcutsBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemShortcutBinding
import ru.alexeystarchikov.moneywallet.helpers.removeLineBreaks
import ru.alexeystarchikov.moneywallet.models.Currency
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class ShortcutsFragment : FragmentBase() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private var _binding: FragmentShortcutsBinding? = null
    private val binding get() = _binding!!
    private lateinit var shortcutsAdapter: ShortcutsAdapter

    override fun onResume() {
        super.onResume()
        refreshList()
        refreshAddButton()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentShortcutsBinding.inflate(inflater, container, false)
        shortcutsAdapter = ShortcutsAdapter(
            database,
            { id, shortText, longText, transaction, tags ->
                val intent = Intent(context, ShortcutEditActivity::class.java)
                ShortcutsHelper.setData(intent, transaction, tags)
                ShortcutsHelper.setId(intent, id)
                ShortcutsHelper.setShortTitle(intent, shortText)
                ShortcutsHelper.setLongTitle(intent, longText)
                startActivity(intent)
            },
            { id, shortText, longText, transaction, tags ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val info = ShortcutsHelper.transactionToShortcut(
                        requireContext(),
                        id,
                        shortText,
                        longText,
                        transaction,
                        tags
                    )
                    val shortcutManager =
                        requireContext().getSystemService(ShortcutManager::class.java)
                    pinShortcut(shortcutManager, info)
                }
            },
            { id, shortText ->
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@ShortcutsAdapter
                AlertDialog.Builder(requireContext())
                    .setTitle(R.string.prefs_shortcuts_remove_title)
                    .setMessage(getString(R.string.prefs_shortcuts_remove_message, shortText))
                    .setNegativeButton(R.string.dialog_cancel, null)
                    .setPositiveButton(R.string.budget_delete) { _: DialogInterface?, _: Int ->
                        val shortcutManager =
                            requireContext().getSystemService(ShortcutManager::class.java)
                                ?: return@setPositiveButton
                        shortcutManager.removeDynamicShortcuts(listOf(id))
                        if (shortcutManager.pinnedShortcuts.find { it.id == id } != null)
                            shortcutManager.disableShortcuts(listOf(id))
                        refreshList()
                    }
                    .show()
            }
        )
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(activity)
            adapter = shortcutsAdapter
        }

        binding.addShortcut.setOnClickListener { addShortcutClick() }

        return binding.root
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun pinShortcut(shortcutManager: ShortcutManager, info: ShortcutInfo) {
        if (!shortcutManager.isRequestPinShortcutSupported)
            return
        val pinnedShortcutCallbackIntent = shortcutManager.createShortcutResultIntent(info)
        val successCallback =
            PendingIntent.getBroadcast(
                context,
                11111,
                pinnedShortcutCallbackIntent,
                PendingIntent.FLAG_IMMUTABLE
            )
        shortcutManager.requestPinShortcut(info, successCallback.intentSender)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun addShortcutClick() {
        startActivity(Intent(context, ShortcutEditActivity::class.java))
    }

    private fun refreshList() {
        val list: MutableList<ShortcutsInfo> = ArrayList()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 && activity != null) {
            val shortcutManager = requireActivity().getSystemService(ShortcutManager::class.java)
            if (shortcutManager != null) {
                for (shortcutInfo in shortcutManager.dynamicShortcuts.filter { it.id != "qrcode_scan" }) {
                    val intent = shortcutInfo.intent
                    if (intent == null || !ShortcutsHelper.hasData(intent.extras)) continue
                    val shortcutsInfo = ShortcutsInfo(
                        shortcutInfo.id,
                        shortcutInfo.shortLabel.toString(),
                        shortcutInfo.longLabel.toString()
                    )
                    val bundle = intent.extras
                    if (bundle != null) {
                        shortcutsInfo.transaction.isConfirmed = ShortcutsHelper.getConfirmed(bundle)
                        shortcutsInfo.transaction.categoryId = ShortcutsHelper.getCategoryId(bundle)
                        shortcutsInfo.transaction.receiverId = ShortcutsHelper.getReceiverId(bundle)
                        shortcutsInfo.transaction.projectId = ShortcutsHelper.getProjectId(bundle)
                        shortcutsInfo.transaction.memo = ShortcutsHelper.getMemo(bundle)
                        shortcutsInfo.transaction.amount = ShortcutsHelper.getAmount(bundle)
                        shortcutsInfo.transaction.accountId = ShortcutsHelper.getAccountId(bundle)
                        shortcutsInfo.transaction.contact = ShortcutsHelper.getContact(bundle)
                        shortcutsInfo.tags = ShortcutsHelper.getTags(bundle)
                    }
                    list.add(shortcutsInfo)
                }
            }
        }
        shortcutsAdapter.setItems(list)
    }

    @SuppressLint("RestrictedApi")
    private fun refreshAddButton() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 && activity != null) {
            val shortcutManager = requireActivity().getSystemService(ShortcutManager::class.java)
            if (shortcutManager != null) {
                var staticCount = 0
                for (si in shortcutManager.manifestShortcuts) {
                    if (si.isEnabled) ++staticCount
                }
                binding.addShortcut.visibility =
                    if (shortcutManager.maxShortcutCountPerActivity - staticCount > shortcutManager.dynamicShortcuts.size) View.VISIBLE else View.GONE
                return
            }
        }
        binding.addShortcut.visibility = View.VISIBLE
    }

    internal class ShortcutViewHolder(
        private val binding: ListItemShortcutBinding,
        private val click: (String, String, String, Transaction, List<String>?) -> Unit,
        private val longClick: (String, String, String, Transaction, List<String>?) -> Unit,
        private val deleteClick: (String, String) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        private var id: String = ""
        private var shortText: String = ""
        private var longText: String = ""
        private var transaction: Transaction? = null
        private var tags: List<String>? = null

        fun bind(
            id: String,
            shortText: String,
            longText: String,
            transaction: Transaction,
            tags: List<String>?,
            database: MoneyWalletDatabase
        ) {
            this.id = id
            this.shortText = shortText
            this.longText = longText
            this.transaction = transaction
            this.tags = tags
            binding.shortText.text = shortText
            binding.longText.text = longText
            when {
                transaction.otherTransactionId != null -> {
                    binding.iconType.setImageResource(R.drawable.ic_arrow_transfer_24dp)
                }

                transaction.amount > BigDecimal.ZERO -> {
                    binding.iconType.setImageResource(R.drawable.ic_arrow_income_24dp)
                }

                else -> {
                    binding.iconType.setImageResource(R.drawable.ic_arrow_expense_24dp)
                }
            }
            binding.iconConfirm.visibility =
                if (transaction.isConfirmed) View.VISIBLE else View.GONE
            val category = database.categoryDao[transaction.categoryId]
            if (category != null) {
                binding.category.visibility = View.VISIBLE
                binding.category.text = category.fullName
            } else {
                binding.category.visibility = View.GONE
            }
            val receiver = database.receiverDao[transaction.receiverId]
            if (receiver != null) {
                binding.receiver.visibility = View.VISIBLE
                binding.receiver.text = receiver.name
            } else {
                binding.receiver.visibility = View.GONE
            }
            val project = database.projectDao[transaction.projectId]
            if (project != null) {
                binding.project.visibility = View.VISIBLE
                binding.project.text = project.name
            } else {
                binding.project.visibility = View.GONE
            }
            val memo = transaction.memo?.trim { it <= ' ' }?.removeLineBreaks() ?: ""
            if (memo.isNotEmpty()) {
                binding.memo.visibility = View.VISIBLE
                binding.memo.text = memo
            } else {
                binding.memo.visibility = View.GONE
            }
            val currency =
                database.currencyDao.getForAccount(transaction.accountId) ?: Currency.UNKNOWN
            binding.amount.text = currency.amountToText(transaction.amount)
            val account = database.accountDao[transaction.accountId]
            if (account != null) {
                binding.accountName.text = account.name
            }
        }

        init {
            binding.cardView.setOnClickListener {
                click(id, shortText, longText, transaction!!, tags)
            }
            binding.cardView.setOnLongClickListener {
                longClick(id, shortText, longText, transaction!!, tags)
                return@setOnLongClickListener true
            }
            binding.shortcutDelete.setOnClickListener { deleteClick(id, shortText) }
        }
    }

    private class ShortcutsAdapter(
        private val database: MoneyWalletDatabase,
        private val click: (String, String, String, Transaction, List<String>?) -> Unit,
        private val longClick: (String, String, String, Transaction, List<String>?) -> Unit,
        private val deleteClick: (String, String) -> Unit
    ) : RecyclerView.Adapter<ShortcutViewHolder>() {
        private var items: List<ShortcutsInfo> = emptyList()
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ShortcutViewHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return ShortcutViewHolder(
                ListItemShortcutBinding.inflate(
                    layoutInflater,
                    parent,
                    false
                ),
                click,
                longClick,
                deleteClick
            )
        }

        override fun onBindViewHolder(holder: ShortcutViewHolder, position: Int) {
            val shortcutsInfo = items[position]
            holder.bind(
                shortcutsInfo.id,
                shortcutsInfo.shortText,
                shortcutsInfo.longText,
                shortcutsInfo.transaction,
                shortcutsInfo.tags,
                database
            )
        }

        override fun getItemCount(): Int {
            return items.size
        }

        fun setItems(list: List<ShortcutsInfo>) {
            items = list
            notifyDataSetChanged()
        }
    }

    companion object {
        fun newInstance(): ShortcutsFragment =
            ShortcutsFragment().apply {
                arguments = Bundle()
            }
    }
}
