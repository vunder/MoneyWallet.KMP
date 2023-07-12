package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.CompoundButton
import androidx.appcompat.app.AlertDialog
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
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
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.databinding.DialogReportProjectSelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemReportProjectBinding
import ru.alexeystarchikov.moneywallet.helpers.ProjectHelper
import ru.alexeystarchikov.moneywallet.helpers.asString
import ru.alexeystarchikov.moneywallet.helpers.toUUID
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject
import kotlin.collections.ArrayList

@AndroidEntryPoint
class BudgetProjectSelectionDialogFragment : DialogFragment() {
    private var mCanHasEmptyProject = false
    private var mIncludeEmptyProject = false
    private var mProjects = emptyList<Project>()
    private var mSelected = mutableSetOf<UUID>()
    private var _binding: DialogReportProjectSelectionBinding? = null
    private val binding get() = _binding!!
    private val mAdapter = ProjectAdapter(::select, ::deselect, ::isSelected)

    @Inject
    lateinit var database: MoneyWalletDatabase

    private var okListener: (() -> Unit)? = null
    private var dismissListener: (() -> Unit)? = null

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
            .setNegativeButton(R.string.dialog_cancel, null)
            .create()
        dialog.setOnShowListener { raiseNoneSelected() }
        return dialog
    }

    override fun onDismiss(dialog: DialogInterface) {
        super.onDismiss(dialog)
        dismissListener?.invoke()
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
            (mCanHasEmptyProject && mIncludeEmptyProject) || mSelected.isNotEmpty()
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

        lifecycleScope.launch {
            database
                .projectRepo
                .all
                .collect { list ->
                    mProjects = list
                    if (ids.isEmpty()) {
                        mSelected.addAll(mProjects.map { it.id })
                    } else {
                        mSelected.addAll(ids.filterNotNull())
                    }
                    mAdapter.setItems(list)
                    raiseNoneSelected()
                }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.searchView.queryTextChangeFlow()
                    .debounce(Settings.SEARCH_DELAY)
                    .distinctUntilChanged()
                    .flatMapMerge { database.projectDao.getAll(it) }
                    .collectLatest(mAdapter::setItems)
            }
        }

        binding.includeEmptyProject.apply {
            setOnCheckedChangeListener { _, isChecked -> includeEmptyProjectChecked(isChecked) }
            isChecked = mIncludeEmptyProject
            visibility = if (mCanHasEmptyProject) View.VISIBLE else View.GONE
        }
        binding.checkAll.setOnClickListener {
            mSelected.addAll(mAdapter.currentList.map { it.project.id })
            mAdapter.notifyItemRangeChanged(0, mAdapter.currentList.size)
            raiseNoneSelected()
        }
        binding.uncheckAll.setOnClickListener {
            mSelected.removeAll(mAdapter.currentList.map { it.project.id }.toSet())
            mAdapter.notifyItemRangeChanged(0, mAdapter.currentList.size)
            raiseNoneSelected()
        }
    }

    private fun getSelectedProjects(): List<Project?> {
        val selected = mutableListOf<Project?>()
        if (!mIncludeEmptyProject || mSelected.size != mProjects.size) {
            if (mIncludeEmptyProject)
                selected.add(null)
            selected.addAll(mProjects.filter { mSelected.contains(it.id) })
        }
        return selected
    }

    private fun select(id: UUID, position: Int) {
        mSelected.add(id)

        val localIds = getAllChildren(id)
        if (localIds.isNotEmpty()) {
            mSelected.addAll(localIds)
            mAdapter.notifyItemRangeChanged(position, localIds.size)
        }

        raiseNoneSelected()
    }

    private fun deselect(id: UUID, position: Int) {
        mSelected.remove(id)

        val localIds = getAllChildren(id)
        if (localIds.isNotEmpty()) {
            mSelected.removeAll(localIds)
            mAdapter.notifyItemRangeChanged(position, localIds.size)
        }

        raiseNoneSelected()
    }

    private fun getAllChildren(id: UUID): Set<UUID> {
        val localIds = mutableSetOf(id)
        val queue: MutableList<Project> = ArrayList()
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
                    localIds.add(mProjects[i].id)
                }
            }
        }
        return localIds
    }

    private fun isSelected(id: UUID): Boolean =
        mSelected.contains(id)

    private class ProjectHolder(
        private val mSelect: (UUID, Int) -> Unit,
        private val mDeselect: (UUID, Int) -> Unit,
        inflater: LayoutInflater,
        parent: ViewGroup
    ) : RecyclerView.ViewHolder(ListItemReportProjectBinding.inflate(inflater, parent, false).root),
        CompoundButton.OnCheckedChangeListener {
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.checkBox)
        lateinit var mProject: Project

        fun bind(project: Project, level: Int, isActivated: Boolean) {
            mCheckBox.setOnCheckedChangeListener(null)
            mProject = project
            mCheckBox.text = String.format(
                "%s%s",
                String(CharArray(level * 5)).replace('\u0000', ' '),
                project.name
            )
            mCheckBox.isChecked = isActivated
            mCheckBox.setOnCheckedChangeListener(this)
        }

        override fun onCheckedChanged(buttonView: CompoundButton, isChecked: Boolean) {
            if (isChecked) mSelect(mProject.id, bindingAdapterPosition) else mDeselect(mProject.id, bindingAdapterPosition)
        }
    }

    private class ProjectAdapter(
        private val mSelect: (UUID, Int) -> Unit,
        private val mDeselect: (UUID, Int) -> Unit,
        private val mIsSelected: (UUID) -> Boolean
    ) : ListAdapter<ProjectAdapter.ProjectItem, ProjectHolder>(callback) {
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

        class ProjectItem(val project: Project, val level: Int)

        override fun getItemId(position: Int): Long =
            getItem(position).project.run { id.mostSignificantBits xor id.leastSignificantBits }

        override fun onBindViewHolder(holder: ProjectHolder, position: Int) {
            val project = getItem(position)
            holder.bind(
                project.project,
                project.level,
                mIsSelected(project.project.id)
            )
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProjectHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return ProjectHolder(mSelect, mDeselect, layoutInflater, parent)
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
        ) = callbackFlow {
            BudgetProjectSelectionDialogFragment().apply {
                okListener = { trySend(getSelectedProjects()) }
                dismissListener = { close() }
                val args = bundleOf(ARG_CAN_HAS_EMPTY_PROJECT to canHasEmptyProject)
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
