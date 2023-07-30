package ru.alexeystarchikov.moneywallet.dialogs

import android.annotation.SuppressLint
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dao.pojo.ProjectWithLevel
import ru.alexeystarchikov.moneywallet.databinding.DialogProjectSelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.*
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeFlow
import java.util.*
import javax.inject.Inject

@AndroidEntryPoint
class ProjectSelectionDialogFragment : DialogFragment() {
    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    private var mProjectSelectionDialogListener: ((Project) -> Unit)? = null
    private var mAdapter: ProjectAdapter? = null
    private var _binding: DialogProjectSelectionBinding? = null
    private val binding get() = _binding!!

    fun setOnProjectSelectionDialogListener(listener: ((Project) -> Unit)?) {
        mProjectSelectionDialogListener = listener
    }

    @SuppressLint("InflateParams")
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogProjectSelectionBinding.inflate(layoutInflater)
        setupDialog()
        return AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .create()
    }

    private fun setupDialog() {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        mAdapter = ProjectAdapter(::setSelectedProject)
        binding.recyclerView.adapter = mAdapter
        val preferences = PreferenceManager.getDefaultSharedPreferences(requireContext())
        lifecycleScope.launch {
            mDatabase
                .projectDao
                .getStructured("")
                .take(1)
                .collect { list ->
                    mAdapter?.submitList(list)
                    val projectId = arguments?.getUUID(ARG_PROJECT_ID)
                        ?: preferences.getUUID("last_used_project_id")
                    val index = list.indexOfFirst { it.id == projectId }
                    if (index >= 0)
                        (binding.recyclerView.layoutManager as? LinearLayoutManager)
                            ?.scrollToPositionWithOffset(index, 20)
                }
        }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                binding.searchView.queryTextChangeFlow()
                    .debounce(Settings.SEARCH_DELAY)
                    .distinctUntilChanged()
                    .flatMapMerge { query ->
                        mDatabase.projectDao.getStructured("")
                            .map { it.toMutableList().apply { filterProjects(this, query) } }
                    }
                    .collectLatest { mAdapter?.submitList(it) }
            }
        }
        if (preferences.getBoolean("activate_project_search", false)) {
            binding.searchView.isIconified = false
        }

        binding.toolbar.inflateMenu(R.menu.menu_project_selection)
        binding.toolbar.menu.findItem(R.id.project_add)?.setOnMenuItemClickListener {
            lifecycleScope.launch {
                ProjectDialogFragment.edit(parentFragmentManager, emptyGuid())
                    .filterNotNull()
                    .collect { setSelectedProject(it) }
            }
            true
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setSelectedProject(project: Project) {
        mProjectSelectionDialogListener?.let {
            val preferences = PreferenceManager.getDefaultSharedPreferences(requireContext())
            preferences.edit()
                .putUUID("last_used_project_id", project.id)
                .apply()
            it.invoke(project)
        }
        dismiss()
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
        onClick: (Project) -> Unit
    ) : RecyclerView.ViewHolder(
        inflater.inflate(R.layout.list_item_simple_project, parent, false)
    ) {
        private val mNameTextView: TextView = itemView.findViewById(R.id.project_name)
        var mProject: ProjectWithLevel? = null

        fun bind(project: ProjectWithLevel) {
            mProject = project
            mNameTextView.text = String.format(
                "%s%s",
                String(CharArray(project.level * 5)).replace('\u0000', ' '),
                mProject!!.name
            )
        }

        init {
            itemView.setOnClickListener {
                onClick.invoke(mProject!!.let {
                    Project(
                        id = it.id,
                        name = it.name,
                        fullName = it.fullName,
                        description = it.description,
                        parentId = it.parentId
                    )
                })
            }
        }
    }

    private class ProjectAdapter(
        private val onClick: (Project) -> Unit
    ) : ListAdapter<ProjectWithLevel, ProjectHolder>(callback) {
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
                            && oldItem.parentId == newItem.parentId
            }
        }

        override fun onBindViewHolder(holder: ProjectHolder, position: Int) {
            val projectItem = getItem(position)
            holder.bind(projectItem)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProjectHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return ProjectHolder(layoutInflater, parent, onClick)
        }
    }

    companion object {
        private val ARG_PROJECT_ID = ProjectSelectionDialogFragment::class.java.name + ".PROJECT_ID"
        private const val MAX_PARENT_LEVEL = 128
        fun newInstance(project: Project?): ProjectSelectionDialogFragment {
            return newInstance(project?.id)
        }

        fun newInstance(projectId: UUID?): ProjectSelectionDialogFragment =
            ProjectSelectionDialogFragment().apply {
                arguments = Bundle().apply {
                    if (projectId != null && projectId.isNotEmpty()) {
                        putUUID(ARG_PROJECT_ID, projectId)
                    }
                }
            }
    }
}
