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
import androidx.lifecycle.Lifecycle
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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.databinding.DialogReportProjectSelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemReportProjectBinding
import ru.alexeystarchikov.moneywallet.helpers.ProjectHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.models.UUIDTypeConverter
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import java.util.regex.Pattern
import javax.inject.Inject
import kotlin.collections.ArrayList

@AndroidEntryPoint
class BudgetProjectSelectionDialogFragment : DialogFragment() {
    private var canHasEmptyProject = false
    private var includeEmptyProject = false
    private var tracker: SelectionTracker<String>? = null
    private var items = emptyList<Project>()
    private var ignoreRecursiveSelection = false
    private var okListener: ((List<Project?>) -> Unit)? = null
    private var cancelListener: (() -> Unit)? = null
    private var _binding: DialogReportProjectSelectionBinding? = null
    private val binding get() = _binding!!
    private val adapter = ProjectAdapter()

    @Inject
    lateinit var database: MoneyWalletDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        canHasEmptyProject = arguments?.getBoolean(ARG_CAN_HAS_EMPTY_PROJECT, false) ?: false
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogReportProjectSelectionBinding.inflate(layoutInflater)
        setupDialog((savedInstanceState ?: arguments)!!)
        val dialog = AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                val projects = mutableListOf<Project?>()

                if (tracker != null) {
                    if (tracker!!.selection.size() != items.size || !includeEmptyProject) {
                        projects.addAll(items.filter {
                            tracker!!.selection.contains(
                                UUIDTypeConverter.fromUUID(it.id)
                            )
                        })
                    }
                    if (includeEmptyProject && tracker!!.selection.size() != items.size) {
                        projects.add(null)
                    }
                }

                okListener?.invoke(projects)
                dialogInterface.dismiss()
            }
            .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int ->
                cancelListener?.invoke()
                dialogInterface.cancel()
            }
            .create()
        dialog.setOnShowListener { raiseNoneSelected() }
        return dialog
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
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

    private fun setupDialog(bundle: Bundle) {
        val ids: MutableList<String?> = ArrayList()
        if (bundle.containsKey(ARG_PROJECTS)) {
            bundle.getString(ARG_PROJECTS, "")
                .split(Pattern.quote(",").toRegex())
                .filter { it.isNotBlank() }
                .forEach { ids.add(if (it == "null") null else it) }
        }

        includeEmptyProject = ids.contains(null) || ids.isEmpty()

        binding.includeEmptyProject.apply {
            setOnCheckedChangeListener { _, isChecked -> includeEmptyProjectChecked(isChecked) }
            isChecked = includeEmptyProject
            visibility = if (canHasEmptyProject) View.VISIBLE else View.GONE
        }
        binding.checkAll.setOnClickListener {
            tracker?.setItemsSelected(items.map { UUIDTypeConverter.fromUUID(it.id) }, true)
            raiseNoneSelected()
        }
        binding.uncheckAll.setOnClickListener {
            tracker?.clearSelection()
            raiseNoneSelected()
        }
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        binding.recyclerView.adapter = adapter

        lifecycleScope.launch {
            database
                .projectRepo
                .all
                .collectLatest { list ->
                    items = list
                    adapter.setItems(list)

                    if (list.isNotEmpty()) {
                        tracker = SelectionTracker.Builder(
                            "mySelection",
                            binding.recyclerView,
                            object : ItemKeyProvider<String>(SCOPE_MAPPED) {
                                override fun getKey(position: Int): String =
                                    binding.recyclerView.adapter!!.getItemId(position).toString()

                                override fun getPosition(key: String): Int {
                                    val viewHolder =
                                        binding.recyclerView.findViewHolderForItemId(
                                            UUID.fromString(
                                                key
                                            )
                                                .let { it.mostSignificantBits xor it.leastSignificantBits })
                                    return viewHolder?.layoutPosition ?: RecyclerView.NO_POSITION
                                }
                            },
                            object : ItemDetailsLookup<String>() {
                                override fun getItemDetails(e: MotionEvent): ItemDetails<String>? {
                                    val view = binding.recyclerView.findChildViewUnder(e.x, e.y)
                                    if (view != null) {
                                        val vh = binding.recyclerView.getChildViewHolder(view)
                                        if (vh is ProjectHolder) {
                                            return object : ItemDetails<String>() {
                                                override fun getPosition(): Int {
                                                    return vh.bindingAdapterPosition
                                                }

                                                override fun getSelectionKey(): String {
                                                    return vh.project!!.id.asString()
                                                }
                                            }
                                        }
                                    }
                                    return null
                                }
                            },
                            StorageStrategy.createStringStorage()
                        )
                            .build()

                        if (ids.isNotEmpty()) {
                            for (id in ids.filterNotNull()) {
                                tracker?.select(id)
                            }
                        } else {
                            list.forEach { tracker?.select(it.id.asString()) }
                        }
                        tracker?.addObserver(object : SelectionTracker.SelectionObserver<String>() {
                            override fun onItemStateChanged(key: String, selected: Boolean) {
                                if (ignoreRecursiveSelection) return
                                ignoreRecursiveSelection = true
                                val localIds: MutableList<String> = ArrayList()
                                val queue: MutableList<Project> = ArrayList()
                                val id = UUIDTypeConverter.toUUID(key)
                                for (item in items) {
                                    if (item.id == id) {
                                        queue.add(item)
                                        break
                                    }
                                }
                                while (queue.isNotEmpty()) {
                                    val (id1) = queue[0]
                                    queue.removeAt(0)
                                    for (i in items.indices) {
                                        if (items[i].parentId == id1) {
                                            queue.add(items[i])
                                            localIds.add(items[i].id.asString())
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
                    .flatMapMerge { database.projectDao.getAllFlow(it) }
                    .collectLatest(adapter::setItems)
            }
        }
    }

    private inner class ProjectHolder(inflater: LayoutInflater, parent: ViewGroup?) :
        RecyclerView.ViewHolder(ListItemReportProjectBinding.inflate(inflater, parent, false).root),
        CompoundButton.OnCheckedChangeListener {
        private val checkBox: CheckBox = itemView.findViewById(R.id.checkBox)
        var project: Project? = null

        fun bind(project: Project?, level: Int, isActivated: Boolean) {
            this.project = project
            checkBox.text = String.format(
                "%s%s",
                String(CharArray(level * 5)).replace('\u0000', ' '),
                project!!.name
            )
            checkBox.isChecked = isActivated
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            val key = project!!.id.asString()
            if (isChecked) tracker!!.select(key) else tracker!!.deselect(key)
        }

        init {
            checkBox.setOnCheckedChangeListener(this)
        }
    }

    private inner class ProjectAdapter : RecyclerView.Adapter<ProjectHolder>() {
        private var mProjects: List<ProjectItem> = ArrayList()
        private var mTracker: SelectionTracker<String>? = null

        fun setTracker(tracker: SelectionTracker<String>?) {
            mTracker = tracker
        }

        override fun getItemCount(): Int = mProjects.size

        override fun onBindViewHolder(holder: ProjectHolder, position: Int) {
            val project = mProjects[position]
            if (mTracker != null) {
                holder.bind(
                    project.project,
                    project.level,
                    mTracker!!.isSelected(UUIDTypeConverter.fromUUID(project.project.id))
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

            val diffResult = DiffUtil.calculateDiff(ProjectItemDiffCallback(mProjects, newItems))
            mProjects = newItems.toList()
            diffResult.dispatchUpdatesTo(this)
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

        override fun getItemId(position: Int): Long =
            mProjects[position].project.run { id.mostSignificantBits xor id.leastSignificantBits }

        inner class ProjectItem(val project: Project, val level: Int)

        inner class ProjectItemDiffCallback(
            val oldItems: List<ProjectItem>,
            var newItems: List<ProjectItem>
        ) : DiffUtil.Callback() {
            override fun getOldListSize(): Int = oldItems.size

            override fun getNewListSize(): Int = newItems.size

            override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean =
                oldItems[oldItemPosition].project.id == newItems[newItemPosition].project.id

            override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
                val oldProject = oldItems[oldItemPosition].project
                val newProject = newItems[newItemPosition].project
                return oldItems[oldItemPosition].level == newItems[newItemPosition].level
                        && oldProject.name == newProject.name
                        && oldProject.description == newProject.description
                        && oldProject.fullName == newProject.fullName
                        && oldProject.parentId == newProject.parentId
            }
        }

        init {
            setHasStableIds(true)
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
        ): Flow<List<Project?>> {
            val channel = Channel<List<Project?>>()
            BudgetProjectSelectionDialogFragment().apply {
                okListener = { channel.trySend(it) }
                cancelListener = { channel.close() }
                val args = Bundle().apply {
                    putBoolean(ARG_CAN_HAS_EMPTY_PROJECT, canHasEmptyProject)
                }
                if (projects.isNotEmpty()) {
                    args.putString(ARG_PROJECTS, projects.joinToString(",") {
                        it?.id?.asString() ?: "null"
                    })
                }
                arguments = args
                show(
                    fragmentManager,
                    BudgetProjectSelectionDialogFragment::class.java.name
                )
            }
            return channel.receiveAsFlow()
        }
    }
}
