package ru.alexeystarchikov.moneywallet.Reports.dialogs

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.CompoundButton
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.selection.ItemDetailsLookup
import androidx.recyclerview.selection.SelectionTracker
import androidx.recyclerview.selection.StorageStrategy
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.reactivex.rxjava3.core.Maybe
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogReportTagSelectionBinding
import ru.alexeystarchikov.moneywallet.models.Tag
import ru.alexeystarchikov.moneywallet.recyclerView.diffCallbacks.TagDiffCallback
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject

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
    private var tracker: SelectionTracker<Long>? = null
    private var items: List<Tag>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
        val reportsViewModel =
            ViewModelProvider(requireActivity(), viewModelFactory).get(ReportsViewModel::class.java)
        val presenter = reportsViewModel.selectedReport.value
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
                cancelListener?.onClick(
                    null
                )
            }
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int ->
                okListener?.onClick(
                    null
                )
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
            withoutTagsChecked(
                isChecked
            )
        }
        binding.checkAll.setOnClickListener {
            tracker?.setItemsSelected(items!!.map { it.id.toLong() }, true)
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
                            MyStableIdKeyProvider(binding.recyclerView),
                            object : ItemDetailsLookup<Long>() {
                                override fun getItemDetails(e: MotionEvent): ItemDetails<Long>? {
                                    val view = binding.recyclerView.findChildViewUnder(e.x, e.y)
                                    if (view != null) {
                                        val vh = binding.recyclerView.getChildViewHolder(view)
                                        if (vh != null) {
                                            return object : ItemDetails<Long>() {
                                                override fun getPosition(): Int {
                                                    return vh.bindingAdapterPosition
                                                }

                                                override fun getSelectionKey(): Long {
                                                    return vh.itemId
                                                }
                                            }
                                        }
                                    }
                                    return null
                                }
                            },
                            StorageStrategy.createLongStorage()
                        )
                            .build()
                        val ids = viewModel.configuration.tags
                        if (ids != null) {
                            for (id in ids) {
                                tracker!!.select(id.toLong())
                            }
                        } else {
                            for (i in list.indices) {
                                tracker!!.select(list[i].id.toLong())
                            }
                        }
                        tracker!!.addObserver(object : SelectionTracker.SelectionObserver<Long?>() {
                            override fun onSelectionChanged() {
                                raiseNoneSelected()
                            }
                        })
                        adapter.setTracker(tracker)
                    }
                    raiseNoneSelected()
                }
        }
        lifecycleScope.launchWhenStarted {
            binding.searchView.queryTextChangeFlow()
                .debounce(Settings.SEARCH_DELAY)
                .distinctUntilChanged()
                .flatMapMerge { database.tagDao.queryAll(it) }
                .collectLatest(adapter::setItems)
        }
    }

    private fun saveState() {
        if (tracker != null) {
            if (tracker!!.selection.size() != items!!.size) {
                //Selected some tags
                val idsArray = IntArray(tracker!!.selection.size())
                var i = 0
                for (id in tracker!!.selection) {
                    idsArray[i++] = id.toInt()
                }
                viewModel.configuration.tags = idsArray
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
        private var tag: Tag? = null
        fun bind(tag: Tag, isActivated: Boolean) {
            this.tag = tag
            mCheckBox.text = tag.name
            mCheckBox.isChecked = isActivated
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            if (isChecked) tracker!!.select(tag!!.id.toLong()) else tracker!!.deselect(tag!!.id.toLong())
        }

        init {
            mCheckBox.setOnCheckedChangeListener(this)
        }
    }

    private inner class TagAdapter : RecyclerView.Adapter<TagHolder>() {
        private var tags: List<Tag> = ArrayList()
        private var mTracker: SelectionTracker<Long>? = null
        fun setTracker(tracker: SelectionTracker<Long>?) {
            mTracker = tracker
        }

        override fun getItemCount(): Int {
            return tags.size
        }

        override fun onBindViewHolder(holder: TagHolder, position: Int) {
            val tag = tags[position]
            if (mTracker != null) {
                holder.bind(tag, mTracker!!.isSelected(tag.id.toLong()))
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

        override fun getItemId(position: Int): Long {
            if (position < 0 || position >= this.itemCount) return -1
            val (id) = tags[position]
            return id.toLong()
        }

        init {
            setHasStableIds(true)
        }
    }

    companion object {
        private const val CAN_HAS_NO_TAGS = "CAN_HAS_NO_TAGS"
        fun select(fragmentManager: FragmentManager?, canHasNoTags: Boolean): Maybe<Unit> {
            return Maybe.create { s ->
                val dialog = TagsSelectionDialogFragment()
                val args = Bundle()
                args.putBoolean(CAN_HAS_NO_TAGS, canHasNoTags)
                dialog.arguments = args
                dialog.okListener = View.OnClickListener {
                    dialog.saveState()
                    s.onSuccess(Unit)
                }
                dialog.cancelListener = View.OnClickListener { s.onComplete() }
                dialog.show(fragmentManager!!, "ReportTagsEditDialog" + Date().time)
            }
        }
    }
}
