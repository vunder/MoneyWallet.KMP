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
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.reactivex.rxjava3.core.Maybe
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.CustomReportViewModel
import ru.alexeystarchikov.moneywallet.Reports.ViewModels.ReportsViewModel
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogReportProjectSelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.ProjectHelper
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject

class ProjectsSelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var database: MoneyWalletDatabase

    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: CustomReportViewModel? = null
    private var canHasEmptyProject = false
    private var includeEmptyProject = false
    private var tracker: SelectionTracker<Long>? = null
    private var items: List<Project>? = null
    private var ignoreRecursiveSelection = false
    private var okListener: (() -> Unit)? = null
    private var cancelListener: (() -> Unit)? = null
    private var _binding: DialogReportProjectSelectionBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
        val reportsViewModel =
            ViewModelProvider(requireActivity(), viewModelFactory).get(ReportsViewModel::class.java)
        val presenter = reportsViewModel.selectedReport.value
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
            tracker?.setItemsSelected(items!!.map { it.id.toLong() }, true)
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
            database.projectDao.all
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
                        val ids = viewModel!!.configuration.projects
                        if (ids != null) {
                            for (id in ids) {
                                tracker!!.select(id.toLong())
                            }
                        } else {
                            for (i in list.indices) {
                                tracker!!.select(list[i].id.toLong())
                            }
                        }
                        tracker!!.addObserver(object : SelectionTracker.SelectionObserver<Long>() {
                            override fun onItemStateChanged(key: Long, selected: Boolean) {
                                if (ignoreRecursiveSelection) return
                                ignoreRecursiveSelection = true
                                val localIds: MutableList<Long> = ArrayList()
                                val queue: MutableList<Project> = ArrayList()
                                val id = key.toInt()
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
                                            localIds.add(items!![i].id.toLong())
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
        lifecycleScope.launchWhenStarted {
            binding.searchView.queryTextChangeFlow()
                .debounce(Settings.SEARCH_DELAY)
                .distinctUntilChanged()
                .flatMapMerge { database.projectDao.getAllFlow(it) }
                .collect(adapter::setItems)
        }
    }

    private fun saveState() {
        if (tracker != null) {
            if (tracker!!.selection.size() != items!!.size) {
                //Selected some projects
                val idsArray = IntArray(tracker!!.selection.size())
                var i = 0
                for (id in tracker!!.selection) {
                    idsArray[i++] = id.toInt()
                }
                viewModel!!.configuration.projects = idsArray
            } else {
                //Selected all projects
                viewModel!!.configuration.projects = null
            }
        }
        if (canHasEmptyProject) {
            viewModel!!.configuration.setConsiderEmptyProject(includeEmptyProject)
        }
    }

    private inner class ProjectHolder(inflater: LayoutInflater, parent: ViewGroup?) :
        RecyclerView.ViewHolder(
            inflater.inflate(
                R.layout.list_item_report_project,
                parent,
                false
            )
        ), CompoundButton.OnCheckedChangeListener {
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.checkBox)
        private var project: Project? = null

        fun bind(project: Project?, level: Int, isActivated: Boolean) {
            this.project = project
            mCheckBox.text = String.format(
                "%s%s",
                String(CharArray(level * 5)).replace('\u0000', ' '),
                project!!.name
            )
            mCheckBox.isChecked = isActivated
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = project!!.id.toLong()
            if (isChecked) tracker!!.select(key) else tracker!!.deselect(key)
        }

        init {
            mCheckBox.setOnCheckedChangeListener(this)
        }
    }

    private inner class ProjectAdapter : RecyclerView.Adapter<ProjectHolder>() {
        private var mProjects: List<ProjectItem> = ArrayList()
        private var mTracker: SelectionTracker<Long>? = null
        fun setTracker(tracker: SelectionTracker<Long>?) {
            mTracker = tracker
        }

        override fun getItemCount(): Int {
            return mProjects.size
        }

        override fun onBindViewHolder(holder: ProjectHolder, position: Int) {
            val project = mProjects[position]
            if (mTracker != null) {
                holder.bind(
                    project.project,
                    project.level,
                    mTracker!!.isSelected(project.project.id.toLong())
                )
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProjectHolder {
            val layoutInflater = LayoutInflater.from(context)
            return ProjectHolder(layoutInflater, parent)
        }

        fun setItems(projects: List<Project>) {
            val newItems: MutableList<ProjectItem> = ArrayList()
            val sorted = projects.sortedWith(compareBy {
                if (!it.fullName.isNullOrBlank()) it.fullName else ProjectHelper.getFullName(
                    it,
                    projects
                )
            })
            for (i in sorted.indices) {
                if (sorted[i].parentId == null) {
                    fillProjects(sorted[i], 0, sorted, newItems)
                }
            }
            mProjects = newItems
            notifyDataSetChanged()
        }

        private fun fillProjects(
            item: Project,
            level: Int,
            projects: List<Project>,
            results: MutableList<ProjectItem>
        ) {
            if (level > MAX_PARENT_LEVEL) {
                return
            }
            results.add(ProjectItem(item, level))
            for (subItem in projects) {
                if (subItem.parentId != null && subItem.parentId == item.id) {
                    fillProjects(subItem, level + 1, projects, results)
                }
            }
        }

        override fun getItemId(position: Int): Long {
            if (position < 0 || position >= this.itemCount) return -1
            return mProjects[position].project.id.toLong()
        }

        inner class ProjectItem(val project: Project, val level: Int)

        init {
            setHasStableIds(true)
        }
    }

    companion object {
        private const val CAN_HAS_EMPTY_PROJECT = "CAN_HAS_EMPTY_PROJECT"
        private const val MAX_PARENT_LEVEL = 128
        fun select(
            fragmentManager: FragmentManager?,
            canHasEmptyProject: Boolean
        ): Maybe<Unit> {
            return Maybe.create { s ->
                val dialog = ProjectsSelectionDialogFragment()
                val args = Bundle()
                args.putBoolean(CAN_HAS_EMPTY_PROJECT, canHasEmptyProject)
                dialog.arguments = args
                dialog.okListener = {
                    dialog.saveState()
                    s.onSuccess(Unit)
                }
                dialog.cancelListener = { s.onComplete() }
                dialog.show(fragmentManager!!, "ReportProjectsEditDialog" + Date().time)
            }
        }
    }
}
