package ru.alexeystarchikov.moneywallet.dialogs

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
import androidx.lifecycle.lifecycleScope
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
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.databinding.DialogReportProjectSelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemReportProjectBinding
import ru.alexeystarchikov.moneywallet.helpers.ProjectHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import java.util.*
import javax.inject.Inject
import kotlin.collections.ArrayList

@AndroidEntryPoint
class BudgetProjectSelectionDialogFragment : DialogFragment() {
    private var mCanHasEmptyProject = false
    private var mIncludeEmptyProject = false
    private lateinit var mTracker: SelectionTracker<String>
    private var mProjects = emptyList<Project>()
    private var mIgnoreRecursiveSelection = false
    private var _binding: DialogReportProjectSelectionBinding? = null
    private val binding get() = _binding!!
    private val mAdapter = ProjectAdapter()

    @Inject
    lateinit var database: MoneyWalletDatabase

    private var okListener: (() -> Unit)? = null
    private var cancelListener: (() -> Unit)? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        mCanHasEmptyProject = arguments?.getBoolean(ARG_CAN_HAS_EMPTY_PROJECT, false) ?: false
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportProjectSelectionBinding.inflate(layoutInflater)
        setupDialog(savedInstanceState ?: arguments ?: Bundle())
        val dialog = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { _: DialogInterface?, _: Int -> okListener?.invoke() }
            .setNegativeButton(R.string.dialog_cancel) { _: DialogInterface?, _: Int -> cancelListener?.invoke() }
            .create()
        dialog.setOnShowListener { raiseNoneSelected() }
        return dialog
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun includeEmptyProjectChecked(checked: Boolean) {
        mIncludeEmptyProject = checked
        raiseNoneSelected()
    }

    private fun raiseNoneSelected() {
        val somethingSelected =
            (mCanHasEmptyProject && mIncludeEmptyProject) || mTracker.hasSelection()
        if (dialog != null) {
            val button = (dialog as AlertDialog).getButton(AlertDialog.BUTTON_POSITIVE)
            if (button != null) {
                button.isEnabled = somethingSelected
            }
        }
    }

    private fun setupDialog(bundle: Bundle) {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = mAdapter

        val ids: MutableList<UUID?> = ArrayList()
        if (bundle.containsKey(ARG_PROJECTS)) {
            bundle.getStringArray(ARG_PROJECTS)
                ?.filter { it.isNotBlank() }
                ?.forEach { ids.add(if (it == "null") null else it.toUUID()) }
        }

        mIncludeEmptyProject = ids.contains(null) || ids.isEmpty()

        mTracker = SelectionTracker.Builder(
            "BudgetProjectsSelector",
            binding.recyclerView,
            object : ItemKeyProvider<String>(SCOPE_MAPPED) {
                override fun getKey(position: Int): String =
                    mProjects[position].id.asString()

                override fun getPosition(key: String): Int {
                    val id = key.toUUID()
                    return mProjects.indexOfFirst { it.id == id }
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
                                    vh.mProject.id.asString()
                            }
                        }
                    }
                    return null
                }
            },
            StorageStrategy.createStringStorage()
        )
            .build()
        mTracker.addObserver(object : SelectionTracker.SelectionObserver<String>() {
            override fun onItemStateChanged(key: String, selected: Boolean) {}

            override fun onSelectionChanged() = raiseNoneSelected()
        })
        mTracker.addObserver(object :
            SelectionTracker.SelectionObserver<String>() {
            override fun onItemStateChanged(key: String, selected: Boolean) {
                if (mIgnoreRecursiveSelection) return
                mIgnoreRecursiveSelection = true
                val localIds: MutableList<String> = ArrayList()
                val queue: MutableList<Project> = ArrayList()
                val id = UUIDTypeConverter.toUUID(key)
                for (item in mProjects) {
                    if (item.id == id) {
                        queue.add(item)
                        break
                    }
                }
                while (queue.isNotEmpty()) {
                    val (id1) = queue[0]
                    queue.removeAt(0)
                    for (i in mProjects.indices) {
                        if (mProjects[i].parentId == id1) {
                            queue.add(mProjects[i])
                            localIds.add(mProjects[i].id.asString())
                        }
                    }
                }
                if (localIds.isNotEmpty()) mTracker.setItemsSelected(
                    localIds,
                    selected
                )
                mIgnoreRecursiveSelection = false
            }

            override fun onSelectionChanged() {
                raiseNoneSelected()
            }
        })
        mAdapter.setTracker(mTracker)

        lifecycleScope.launch {
            database
                .projectRepo
                .all
                .collect { list ->
                    mProjects = list
                    if (ids.isEmpty()) {
                        mTracker.setItemsSelected(mProjects.map { it.id.asString() }, true)
                    } else {
                        ids.filterNotNull().forEach { mTracker.select(it.asString()) }
                    }
                    mAdapter.setItems(list)
                    raiseNoneSelected()
                }
        }
//        lifecycleScope.launch {
//            repeatOnLifecycle(Lifecycle.State.STARTED) {
//                binding.searchView.queryTextChangeFlow()
//                    .debounce(Settings.SEARCH_DELAY)
//                    .distinctUntilChanged()
//                    .flatMapMerge { database.projectDao.getAllFlow(it) }
//                    .collectLatest(mAdapter::setItems)
//            }
//        }
        binding.includeEmptyProject.apply {
            setOnCheckedChangeListener { _, isChecked -> includeEmptyProjectChecked(isChecked) }
            isChecked = mIncludeEmptyProject
            visibility = if (mCanHasEmptyProject) View.VISIBLE else View.GONE
        }
        binding.checkAll.setOnClickListener {
            mTracker.setItemsSelected(mProjects.map { UUIDTypeConverter.fromUUID(it.id) }, true)
            raiseNoneSelected()
        }
        binding.uncheckAll.setOnClickListener {
            mTracker.clearSelection()
            raiseNoneSelected()
        }
    }

    private fun getSelectedProjects(): List<Project?> {
        val selected = mutableListOf<Project?>()
        if (mIncludeEmptyProject)
            selected.add(null)
        selected.addAll(mProjects.filter { mTracker.selection.contains(it.id.asString()) })
        return selected
    }

    private class ProjectHolder(
        private val mTracker: SelectionTracker<String>,
        inflater: LayoutInflater,
        parent: ViewGroup
    ) : RecyclerView.ViewHolder(ListItemReportProjectBinding.inflate(inflater, parent, false).root),
        CompoundButton.OnCheckedChangeListener {
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.checkBox)
        lateinit var mProject: Project

        fun bind(project: Project, level: Int, isActivated: Boolean) {
            mProject = project
            mCheckBox.text = String.format(
                "%s%s",
                String(CharArray(level * 5)).replace('\u0000', ' '),
                project.name
            )
            mCheckBox.isChecked = isActivated
        }

        fun unbind() {
            mCheckBox.setOnCheckedChangeListener(null)
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = mProject.id.asString()
            if (isChecked) mTracker.select(key) else mTracker.deselect(key)
        }

        init {
            mCheckBox.setOnCheckedChangeListener(this)
        }
    }

    private class ProjectAdapter :
        ListAdapter<ProjectAdapter.ProjectItem, ProjectHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<ProjectItem>() {
                override fun areItemsTheSame(oldItem: ProjectItem, newItem: ProjectItem) =
                    oldItem.project.id == newItem.project.id

                override fun areContentsTheSame(oldItem: ProjectItem, newItem: ProjectItem) =
                    oldItem.project.name == newItem.project.name
                            && oldItem.project.description == newItem.project.description
                            && oldItem.project.fullName == newItem.project.fullName
                            && oldItem.project.parentId == newItem.project.parentId
            }
        }

        private lateinit var mTracker: SelectionTracker<String>

        fun setTracker(tracker: SelectionTracker<String>) {
            mTracker = tracker
        }

        class ProjectItem(val project: Project, val level: Int)

        override fun getItemId(position: Int): Long =
            getItem(position).project.run { id.mostSignificantBits xor id.leastSignificantBits }

        override fun onBindViewHolder(holder: ProjectHolder, position: Int) {
            val project = getItem(position)
            holder.bind(
                project.project,
                project.level,
                mTracker.isSelected(project.project.id.asString())
            )
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProjectHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return ProjectHolder(mTracker, layoutInflater, parent)
        }

        override fun onViewRecycled(holder: ProjectHolder) {
            holder.unbind()
            super.onViewRecycled(holder)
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

            submitList(newItems)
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
    }

    companion object {
        private const val MAX_PARENT_LEVEL = 128
        private val ARG_CAN_HAS_EMPTY_PROJECT =
            BudgetProjectSelectionDialogFragment::class.java.name + ".CAN_HAS_EMPTY_PROJECT"
        private val ARG_PROJECTS =
            BudgetProjectSelectionDialogFragment::class.java.name + ".PROJECTS"

        fun select(
            fragmentManager: FragmentManager,
            projects: List<Project?>,
            canHasEmptyProject: Boolean
        ) = channelFlow {
            BudgetProjectSelectionDialogFragment().apply {
                okListener = { lifecycleScope.launch { channel.send(getSelectedProjects()) } }
                cancelListener = { channel.close() }
                val args = Bundle().apply {
                    putBoolean(ARG_CAN_HAS_EMPTY_PROJECT, canHasEmptyProject)
                }
                if (projects.isNotEmpty()) {
                    args.putStringArray(
                        ARG_PROJECTS,
                        projects.map { it?.id?.asString() ?: "null" }.toTypedArray()
                    )
                }
                arguments = args
                show(
                    fragmentManager,
                    BudgetProjectSelectionDialogFragment::class.java.name
                )
                awaitClose()
            }
        }
    }
}
