package ru.alexeystarchikov.moneywallet.Preferences

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.DialogInterface
import android.content.Intent
import android.content.pm.ShortcutManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.FragmentShortcutsBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemShortcutBinding
import ru.alexeystarchikov.moneywallet.models.Transaction
import java.math.BigDecimal
import java.util.*
import javax.inject.Inject

class ShortcutsFragment : Fragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    private var _binding: FragmentShortcutsBinding? = null
    private val binding get() = _binding!!
    private var shortcutsAdapter: ShortcutsAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (requireActivity().application as App).appComponent.inject(this)
    }

    override fun onResume() {
        super.onResume()
        refreshList()
        refreshAddButton()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        _binding = FragmentShortcutsBinding.inflate(inflater, container, false)
        shortcutsAdapter = ShortcutsAdapter()
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(activity)
            adapter = shortcutsAdapter
        }

        binding.addShortcut.setOnClickListener { addShortcutClick() }

        return binding.root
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
                for (shortcutInfo in shortcutManager.dynamicShortcuts) {
                    val intent = shortcutInfo.intent
                    if (intent == null || !ShortcutsHelper.hasData(intent.extras)) continue
                    val shortcutsInfo = ShortcutsInfo(
                        shortcutInfo.id,
                        if (shortcutInfo.shortLabel != null) shortcutInfo.shortLabel.toString() else null,
                        if (shortcutInfo.longLabel != null) shortcutInfo.longLabel.toString() else null
                    )
                    shortcutsInfo.transaction = Transaction()
                    val bundle = intent.extras
                    if (bundle != null) {
                        shortcutsInfo.transaction.isConfirmed = ShortcutsHelper.getConfirmed(bundle)
                        shortcutsInfo.transaction.categoryId = ShortcutsHelper.getCategoryId(bundle)
                        shortcutsInfo.transaction.receiverId = ShortcutsHelper.getReceiverId(bundle)
                        shortcutsInfo.transaction.projectId = ShortcutsHelper.getProjectId(bundle)
                        shortcutsInfo.transaction.memo = ShortcutsHelper.getMemo(bundle)
                        shortcutsInfo.transaction.amount = ShortcutsHelper.getAmount(bundle)
                        shortcutsInfo.transaction.accountId = ShortcutsHelper.getAccountId(bundle)
                        shortcutsInfo.tags = ShortcutsHelper.getTags(bundle)
                    }
                    list.add(shortcutsInfo)
                }
            }
        }
        shortcutsAdapter!!.setItems(list)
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
                binding.addShortcut.visibility = if (shortcutManager.maxShortcutCountPerActivity - staticCount > shortcutManager.dynamicShortcuts.size) View.VISIBLE else View.GONE
                return
            }
        }
        binding.addShortcut.visibility = View.VISIBLE
    }

    internal inner class ShortcutViewHolder(private val binding: ListItemShortcutBinding) : RecyclerView.ViewHolder(binding.root), View.OnClickListener {
        private var id: String? = null
        private var shortText: String? = null
        private var longText: String? = null
        private var transaction: Transaction? = null
        private var tags: List<String>? = null

        fun bind(id: String?, shortText: String?, longText: String?, transaction: Transaction, tags: List<String>?) {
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
            binding.iconConfirm.visibility = if (transaction.isConfirmed) View.VISIBLE else View.GONE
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
            val memo = if (transaction.memo != null) transaction.memo!!.trim { it <= ' ' }.replace("\r", "\r\n").replace("\r\n\n", "\r\n") else ""
            if (memo.isNotEmpty()) {
                binding.memo.visibility = View.VISIBLE
                binding.memo.text = memo
            } else {
                binding.memo.visibility = View.GONE
            }
            val currency = database.currencyDao.getForAccount(transaction.accountId)
            binding.amount.text = currency.amountToText(transaction.amount)
            val account = database.accountDao[transaction.accountId]
            if (account != null) {
                binding.accountName.text = account.name
            }
        }

        override fun onClick(v: View) {
            val intent = Intent(context, ShortcutEditActivity::class.java)
            ShortcutsHelper.setData(intent, transaction, tags)
            ShortcutsHelper.setId(intent, id)
            ShortcutsHelper.setShortTitle(intent, shortText)
            ShortcutsHelper.setLongTitle(intent, longText)
            startActivity(intent)
        }

        init {
            binding.cardView.setOnClickListener(this)
            binding.shortcutDelete.setOnClickListener {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@setOnClickListener
                val activity = activity ?: return@setOnClickListener
                AlertDialog.Builder(activity)
                    .setTitle(R.string.prefs_shortcuts_remove_title)
                    .setMessage(getString(R.string.prefs_shortcuts_remove_message, shortText))
                    .setNegativeButton(R.string.dialog_cancel, null)
                    .setPositiveButton(R.string.budget_delete) { _: DialogInterface?, _: Int ->
                        val shortcutManager = activity.getSystemService(ShortcutManager::class.java)
                            ?: return@setPositiveButton
                        val shortcuts = shortcutManager.dynamicShortcuts
                        //Finding existing index
                        var index = -1
                        for (i in shortcuts.indices) {
                            if (shortcuts[i].id == id) {
                                index = i
                                break
                            }
                        }
                        if (index >= 0) {
                            shortcuts.removeAt(index)
                            shortcutManager.removeAllDynamicShortcuts()
                            shortcutManager.dynamicShortcuts = shortcuts
                            refreshList()
                        }
                    }
                    .show()
            }
        }
    }

    private inner class ShortcutsAdapter : RecyclerView.Adapter<ShortcutViewHolder>() {
        private var items: List<ShortcutsInfo> = emptyList()
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ShortcutViewHolder {
            val layoutInflater = LayoutInflater.from(context)
            return ShortcutViewHolder(ListItemShortcutBinding.inflate(layoutInflater, parent, false))
        }

        override fun onBindViewHolder(holder: ShortcutViewHolder, position: Int) {
            val shortcutsInfo = items[position]
            holder.bind(shortcutsInfo.id, shortcutsInfo.shortText, shortcutsInfo.longText, shortcutsInfo.transaction, shortcutsInfo.tags)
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
        fun newInstance(): ShortcutsFragment {
            val fragment = ShortcutsFragment()
            val args = Bundle()
            fragment.arguments = args
            return fragment
        }
    }
}
