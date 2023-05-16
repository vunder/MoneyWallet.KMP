package ru.alexeystarchikov.moneywallet.Reports.dialogs

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.DialogInterface
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.CompoundButton
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.selection.ItemDetailsLookup
import androidx.recyclerview.selection.ItemKeyProvider
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.selection.StorageStrategy
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.databinding.DialogReportTagSelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.recyclerView.diffCallbacks.TagDiffCallback
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class TagsSelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var okListener: View.OnClickListener? = null
    private var cancelListener: View.OnClickListener? = null
    private lateinit var viewModel: CustomReportViewModel
    private var canHasNoTags = false
    private var withoutTags = false
    private var tracker: SelectionTracker<String>? = null
    private var items: List<Tag>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val presenter = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            arguments?.getSerializable("presenter", ReportPresenter::class.java)
        else
            arguments?.getSerializable("presenter") as? ReportPresenter
        if (presenter != null) {
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory)[presenter.ReportType]
            viewModel.setPresenter(presenter, requireActivity())
            withoutTags = viewModel.configuration.withoutTags()
        }
        canHasNoTags = arguments?.getBoolean(CAN_HAS_NO_TAGS, true) ?: true
    }

    @SuppressLint("InflateParams")
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogReportTagSelectionBinding.inflate(layoutInflater)
        setupDialog(binding)
        val builder = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setTitle(R.string.report_settings_tags)
            .setNegativeButton(R.string.dialog_cancel) { _: DialogInterface?, _: Int ->
                cancelListener?.onClick(null)
            }
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int ->
                okListener?.onClick(null)
            }
        val dialog = builder.create()
        dialog.setOnShowListener { raiseNoneSelected() }
        return dialog
    }

    private fun withoutTagsChecked(checked: Boolean) {
        withoutTags = checked
        raiseNoneSelected()
    }

    private fun raiseNoneSelected() {
        val none = (!canHasNoTags || !withoutTags) && (tracker == null || !tracker!!.hasSelection())
        if (dialog != null) {
            val button = (dialog as AlertDialog?)!!.getButton(AlertDialog.BUTTON_POSITIVE)
            if (button != null) {
                button.isEnabled = !none
            }
        }
    }

    private fun setupDialog(binding: DialogReportTagSelectionBinding) {
        binding.withoutTags.setOnCheckedChangeListener { _, isChecked ->
            withoutTagsChecked(isChecked)
        }
        binding.checkAll.setOnClickListener {
            tracker?.setItemsSelected(items!!.map { it.id.asString() }, true)
            raiseNoneSelected()
        }
        binding.uncheckAll.setOnClickListener {
            tracker?.clearSelection()
            raiseNoneSelected()
        }
        binding.withoutTags.isChecked = withoutTags
        binding.withoutTags.visibility = if (canHasNoTags) View.VISIBLE else View.GONE
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        val adapter = TagAdapter()
        binding.recyclerView.adapter = adapter

        lifecycleScope.launch {
            database.tagDao.observeAll()
                .collect { list ->
                    items = list
                    adapter.setItems(list)
                    if (list.isNotEmpty()) {
                        tracker = SelectionTracker.Builder(
                            "mySelection",
                            binding.recyclerView,
                            object : ItemKeyProvider<String>(SCOPE_MAPPED) {
                                override fun getKey(position: Int): String =
                                    (binding.recyclerView.adapter as TagAdapter).tags[position].id.asString()

                                override fun getPosition(key: String): Int {
                                    val id = key.toUUID()
                                    return (binding.recyclerView.adapter as TagAdapter).tags.indexOfFirst { it.id == id }
                                }
                            },
                            object : ItemDetailsLookup<String>() {
                                override fun getItemDetails(e: MotionEvent): ItemDetails<String>? {
                                    val view = binding.recyclerView.findChildViewUnder(e.x, e.y)
                                    if (view != null) {
                                        val vh = binding.recyclerView.getChildViewHolder(view)
                                        if (vh is TagHolder) {
                                            return object : ItemDetails<String>() {
                                                override fun getPosition(): Int =
                                                    vh.bindingAdapterPosition

                                                override fun getSelectionKey(): String =
                                                    vh.tag!!.id.asString()
                                            }
                                        }
                                    }
                                    return null
                                }
                            },
                            StorageStrategy.createStringStorage()
                        )
                            .build()
                        val ids = viewModel.configuration.tags
                        if (ids != null) {
                            ids.forEach { tracker!!.select(it.asString()) }
                        } else {
                            list.forEach { tracker!!.select(it.id.asString()) }
                        }
                        tracker!!.addObserver(object :
                            SelectionTracker.SelectionObserver<String?>() {
                            override fun onSelectionChanged() = raiseNoneSelected()
                        })
                        adapter.setTracker(tracker)
                    }
                    raiseNoneSelected()
                }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.searchView.queryTextChangeFlow()
                    .debounce(Settings.SEARCH_DELAY)
                    .distinctUntilChanged()
                    .flatMapMerge { database.tagDao.queryAll(it) }
                    .collectLatest(adapter::setItems)
            }
        }
    }

    private fun saveState() {
        if (tracker != null) {
            if (tracker!!.selection.isEmpty && withoutTags) {
                // No tags
                viewModel.configuration.tags = emptyList()
            } else if (tracker!!.selection.size() != items!!.size) {
                //Selected some tags
                viewModel.configuration.tags = tracker!!.selection.map { it.toUUID() }
            } else {
                //Selected all tags
                viewModel.configuration.tags = null
            }
        }
        if (canHasNoTags) viewModel.configuration.setWithoutTags(withoutTags)
    }

    private inner class TagHolder(inflater: LayoutInflater, parent: ViewGroup?) :
        RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_report_project, parent, false)),
        CompoundButton.OnCheckedChangeListener {
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.checkBox)
        var tag: Tag? = null
        fun bind(tag: Tag, isActivated: Boolean) {
            this.tag = tag
            mCheckBox.text = tag.name
            mCheckBox.isChecked = isActivated
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            if (isChecked) tracker!!.select(tag!!.id.asString()) else tracker!!.deselect(tag!!.id.asString())
        }

        init {
            mCheckBox.setOnCheckedChangeListener(this)
        }
    }

    private inner class TagAdapter : RecyclerView.Adapter<TagHolder>() {
        var tags: List<Tag> = ArrayList()
        private var mTracker: SelectionTracker<String>? = null
        fun setTracker(tracker: SelectionTracker<String>?) {
            mTracker = tracker
        }

        override fun getItemCount(): Int = tags.size

        override fun onBindViewHolder(holder: TagHolder, position: Int) {
            val tag = tags[position]
            if (mTracker != null) {
                holder.bind(tag, mTracker!!.isSelected(tag.id.asString()))
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TagHolder {
            val layoutInflater = LayoutInflater.from(context)
            return TagHolder(layoutInflater, parent)
        }

        fun setItems(tags: List<Tag>) {
            val diffResult = DiffUtil.calculateDiff(TagDiffCallback(this.tags, tags))
            this.tags = tags.toList()
            diffResult.dispatchUpdatesTo(this)
        }

        override fun getItemId(position: Int): Long =
            tags[position].run { id.mostSignificantBits xor id.leastSignificantBits }

        init {
            setHasStableIds(true)
        }
    }

    companion object {
        private const val CAN_HAS_NO_TAGS = "CAN_HAS_NO_TAGS"

        fun select(presenter: ReportPresenter, fragmentManager: FragmentManager?, canHasNoTags: Boolean) = channelFlow {
            val dialog = TagsSelectionDialogFragment()
            val args = bundleOf("presenter" to presenter)
            args.putBoolean(CAN_HAS_NO_TAGS, canHasNoTags)
            dialog.arguments = args
            dialog.okListener = View.OnClickListener {
                dialog.saveState()
                dialog.lifecycleScope.launch {
                    this@channelFlow.send(Unit)
                    this@channelFlow.close()
                }
            }
            dialog.cancelListener = View.OnClickListener { this@channelFlow.close() }
            dialog.show(fragmentManager!!, "ReportTagsEditDialog" + Date().time)
            awaitClose()
        }
    }
}
