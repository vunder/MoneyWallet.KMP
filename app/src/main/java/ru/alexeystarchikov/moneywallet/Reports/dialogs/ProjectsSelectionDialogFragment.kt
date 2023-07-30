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
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Reports.models.ReportPresenter
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dao.pojo.CategoryWithLevel
import ru.alexeystarchikov.moneywallet.dao.pojo.ProjectWithLevel
import ru.alexeystarchikov.moneywallet.databinding.DialogReportProjectSelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.ProjectHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class ProjectsSelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: CustomReportViewModel? = null
    private var canHasEmptyProject = false
    private var includeEmptyProject = false
    private var tracker: SelectionTracker<String>? = null
    private var items: List<ProjectWithLevel>? = null
    private var ignoreRecursiveSelection = false
    private var okListener: (() -> Unit)? = null
    private var cancelListener: (() -> Unit)? = null
    private var _binding: DialogReportProjectSelectionBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val presenter = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            arguments?.getSerializable("presenter", ReportPresenter::class.java)
        else
            arguments?.getSerializable("presenter") as? ReportPresenter
        if (presenter != null) {
            viewModel = ViewModelProvider(requireActivity(), viewModelFactory)[presenter.ReportType]
            viewModel?.setPresenter(presenter, requireActivity())
            includeEmptyProject = viewModel?.configuration?.considerEmptyProject() ?: false
        }
        canHasEmptyProject = arguments?.getBoolean(CAN_HAS_EMPTY_PROJECT, true) ?: true
    }

    @SuppressLint("InflateParams")
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportProjectSelectionBinding.inflate(layoutInflater)
        setupDialog()
        val builder = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setTitle(R.string.report_settings_projects)
            .setNegativeButton(R.string.dialog_cancel) { _: DialogInterface?, _: Int -> cancelListener?.invoke() }
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int -> okListener?.invoke() }
        val dialog = builder.create()
        dialog.setOnShowListener { raiseNoneSelected() }
        return dialog
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun includeEmptyProjectChecked(checked: Boolean) {
        includeEmptyProject = checked
        raiseNoneSelected()
    }

    private fun raiseNoneSelected() {
        val none =
            (!canHasEmptyProject || !includeEmptyProject) && (tracker == null || !tracker!!.hasSelection())
        if (dialog != null) {
            val button = (dialog as AlertDialog?)!!.getButton(AlertDialog.BUTTON_POSITIVE)
            if (button != null) {
                button.isEnabled = !none
            }
        }
    }

    private fun setupDialog() {
        binding.includeEmptyProject.apply {
            setOnCheckedChangeListener { _, isChecked -> includeEmptyProjectChecked(isChecked) }
            isChecked = includeEmptyProject
            visibility = if (canHasEmptyProject) View.VISIBLE else View.GONE
        }
        binding.checkAll.setOnClickListener {
            tracker?.setItemsSelected(items!!.map { it.id.asString() }, true)
            raiseNoneSelected()
        }
        binding.uncheckAll.setOnClickListener {
            tracker?.clearSelection()
            raiseNoneSelected()
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        val adapter = ProjectAdapter()
        binding.recyclerView.adapter = adapter

        lifecycleScope.launch {
            database.projectDao.getStructured("")
                .take(1)
                .collect { list ->
                    items = list
                    adapter.submitList(list)
                    if (list.isNotEmpty()) {
                        tracker = SelectionTracker.Builder(
                            "mySelection",
                            binding.recyclerView,
                            object : ItemKeyProvider<String>(SCOPE_MAPPED) {
                                override fun getKey(position: Int): String {
                                    val viewHolder =
                                        binding.recyclerView.findViewHolderForAdapterPosition(
                                            position
                                        ) as ProjectHolder
                                    return viewHolder.project.id.asString()
                                }

                                override fun getPosition(key: String): Int {
                                    val id = key.toUUID()
                                    return items!!.indexOfFirst { it.id == id }
                                }
                            },
                            object : ItemDetailsLookup<String>() {
                                override fun getItemDetails(e: MotionEvent): ItemDetails<String>? {
                                    val view = binding.recyclerView.findChildViewUnder(e.x, e.y)
                                    if (view != null) {
                                        val vh = binding.recyclerView.getChildViewHolder(view)
                                        if (vh is ProjectHolder) {
                                            return object : ItemDetails<String>() {
                                                override fun getPosition(): Int =
                                                    vh.bindingAdapterPosition

                                                override fun getSelectionKey(): String =
                                                    vh.project.id.asString()
                                            }
                                        }
                                    }
                                    return null
                                }
                            },
                            StorageStrategy.createStringStorage()
                        )
                            .build()
                        val ids = viewModel!!.configuration.projects
                        if (ids != null) {
                            ids.forEach { tracker!!.select(it.asString()) }
                        } else {
                            list.forEach { tracker!!.select(it.id.asString()) }
                        }
                        tracker!!.addObserver(object :
                            SelectionTracker.SelectionObserver<String>() {
                            override fun onItemStateChanged(key: String, selected: Boolean) {
                                if (ignoreRecursiveSelection) return
                                ignoreRecursiveSelection = true
                                val localIds = mutableListOf<String>()
                                val queue = mutableListOf<ProjectWithLevel>()
                                val id = key.toUUID()
                                for (item in items!!) {
                                    if (item.id == id) {
                                        queue.add(item)
                                        break
                                    }
                                }
                                while (queue.isNotEmpty()) {
                                    val (id1) = queue[0]
                                    queue.removeAt(0)
                                    for (i in items!!.indices) {
                                        if (items!![i].parentId == id1) {
                                            queue.add(items!![i])
                                            localIds.add(items!![i].id.asString())
                                        }
                                    }
                                }
                                if (localIds.isNotEmpty()) tracker!!.setItemsSelected(
                                    localIds,
                                    selected
                                )
                                ignoreRecursiveSelection = false
                            }

                            override fun onSelectionChanged() {
                                raiseNoneSelected()
                            }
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
                    .flatMapMerge { query ->
                        database.projectDao.getStructured("")
                            .map { it.toMutableList().apply { filterProjects(this, query) } }
                    }
                    .collect(adapter::submitList)
            }
        }
    }

    private fun saveState() {
        if (tracker != null) {
            if (tracker!!.selection.size() != items!!.size) {
                //Selected some projects
                viewModel!!.configuration.projects = tracker!!.selection.map { it.toUUID() }
            } else {
                //Selected all projects
                viewModel!!.configuration.projects = null
            }
        }
        if (canHasEmptyProject) {
            viewModel!!.configuration.setConsiderEmptyProject(includeEmptyProject)
        }
    }

    private fun filterProjects(projects: MutableList<ProjectWithLevel>, query: String) {
        if (query.isBlank())
            return

        // Going from the bottom to the top because items will be sorted in a tree:
        // children will always follow right after the parent
        var i = projects.size
        var parentId: UUID? = null
        while (--i >= 0) {
            if (projects[i].name.contains(query, true)) {// Found matching item
                parentId = projects[i].parentId
                while (--i >= 0 && projects[i].level != 0) {// Going up until parent
                    if (projects[i].id == parentId) {
                        parentId = projects[i].parentId
                    } else {
                        projects.removeAt(i)
                    }
                }
            } else {
                projects.removeAt(i)
            }
        }
    }

    private class ProjectHolder(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        private val onChecked: (key: String, isChecked: Boolean) -> Unit
    ) : RecyclerView.ViewHolder(
        inflater.inflate(
            R.layout.list_item_report_project,
            parent,
            false
        )
    ), CompoundButton.OnCheckedChangeListener {
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.checkBox)
        lateinit var project: ProjectWithLevel

        fun bind(project: ProjectWithLevel, isActivated: Boolean) {
            this.project = project
            mCheckBox.text = String.format(
                "%s%s",
                String(CharArray(project.level * 5)).replace('\u0000', ' '),
                project.name
            )
            mCheckBox.isChecked = isActivated
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = project.id.asString()
            onChecked(key, isChecked)
        }

        init {
            mCheckBox.setOnCheckedChangeListener(this)
        }
    }

    private class ProjectAdapter : ListAdapter<ProjectWithLevel, ProjectHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<ProjectWithLevel>() {
                override fun areItemsTheSame(oldItem: ProjectWithLevel, newItem: ProjectWithLevel) =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(
                    oldItem: ProjectWithLevel,
                    newItem: ProjectWithLevel
                ) =
                    oldItem.name == newItem.name
                            && oldItem.description == newItem.description
                            && oldItem.fullName == newItem.fullName
            }
        }

        private var mTracker: SelectionTracker<String>? = null

        fun setTracker(tracker: SelectionTracker<String>?) {
            mTracker = tracker
        }

        override fun onBindViewHolder(holder: ProjectHolder, position: Int) {
            val project = getItem(position)
            holder.bind(
                project,
                mTracker?.isSelected(project.id.asString()) ?: false
            )
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProjectHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return ProjectHolder(layoutInflater, parent) { key, isChecked ->
                if (isChecked) mTracker!!.select(key) else mTracker!!.deselect(key)
            }
        }

        override fun getItemId(position: Int): Long =
            getItem(position).run { id.mostSignificantBits xor id.leastSignificantBits }

        init {
            setHasStableIds(true)
        }
    }

    companion object {
        private const val CAN_HAS_EMPTY_PROJECT = "CAN_HAS_EMPTY_PROJECT"
        private const val MAX_PARENT_LEVEL = 128

        fun select(
            presenter: ReportPresenter,
            fragmentManager: FragmentManager?,
            canHasEmptyProject: Boolean
        ) = channelFlow {
            val dialog = ProjectsSelectionDialogFragment()
            val args = bundleOf("presenter" to presenter)
            args.putBoolean(CAN_HAS_EMPTY_PROJECT, canHasEmptyProject)
            dialog.arguments = args
            dialog.okListener = {
                dialog.saveState()
                dialog.lifecycleScope.launch {
                    this@channelFlow.send(Unit)
                    this@channelFlow.channel.close()
                }
            }
            dialog.cancelListener = {
                dialog.lifecycleScope.launch {
                    this@channelFlow.channel.close()
                }
            }
            dialog.show(fragmentManager!!, "ReportProjectsEditDialog" + Date().time)
            awaitClose()
        }
    }
}
