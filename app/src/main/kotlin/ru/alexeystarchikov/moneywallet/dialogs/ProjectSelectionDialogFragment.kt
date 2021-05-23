package ru.alexeystarchikov.moneywallet.dialogs

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.dialogs.ProjectDialogFragment.Companion.edit
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.Settings
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogProjectSelectionBinding
import ru.alexeystarchikov.moneywallet.helpers.ProjectHelper
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.rxExtensions.queryTextChangeEvents
import java.util.*
import javax.inject.Inject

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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
    }

    @SuppressLint("InflateParams")
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogProjectSelectionBinding.inflate(LayoutInflater.from(context))
        setupDialog()
        return AlertDialog.Builder(context)
            .setCancelable(true)
            .setView(binding.root)
            .create()
    }

    private fun setupDialog() {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        mAdapter = ProjectAdapter()
        binding.recyclerView.adapter = mAdapter
        if (context != null) {
            val preferences = PreferenceManager.getDefaultSharedPreferences(context)
            mDatabase
                .projectDao
                .all
                .observe(this, { list ->
                    mAdapter!!.setItems(list, "")
                    if (list != null) {
                        val projectId = arguments?.getInt(ARG_PROJECT_ID, 0)
                            ?: preferences.getInt("last_used_project_id", 0)
                        if (projectId > 0) {
                            for (i in list.indices) {
                                if (list[i].id == projectId) {
                                    (binding.recyclerView.layoutManager as? LinearLayoutManager)?.scrollToPositionWithOffset(
                                        i,
                                        20
                                    )
                                    break
                                }
                            }
                        }
                    }
                })
            lifecycleScope.launchWhenStarted {
                binding.searchView.queryTextChangeEvents()
                    .debounce(Settings.SEARCH_DELAY)
                    .distinctUntilChanged()
                    .collectLatest { searchText -> queryProjects(searchText) }
            }
            if (preferences.getBoolean("activate_project_search", false)) {
                binding.searchView.isIconified = false
            }
        }
        binding.toolbar.inflateMenu(R.menu.menu_project_selection)
        binding.toolbar.menu.findItem(R.id.project_add)?.setOnMenuItemClickListener {
            edit(parentFragmentManager, 0)
                .filter { it != null }
                .doOnSuccess { setSelectedProject(it!!) }
                .subscribe()
            true
        }
    }

    private fun queryProjects(searchText: String) {
        mDatabase
            .projectDao
            .all
            .observe(this, { list -> mAdapter!!.setItems(list, searchText) })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setSelectedProject(project: Project) {
        mProjectSelectionDialogListener?.let {
            val preferences = PreferenceManager.getDefaultSharedPreferences(context)
            preferences.edit()
                .putInt("last_used_project_id", project.id)
                .apply()
            it.invoke(project)
        }
        dismiss()
    }

    private inner class ProjectHolder(inflater: LayoutInflater, parent: ViewGroup?) :
        RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_simple_project, parent, false)),
        View.OnClickListener {
        private val mNameTextView: TextView
        var mProject: Project? = null

        fun bind(project: Project?, level: Int) {
            mProject = project
            mNameTextView.text = String.format(
                "%s%s",
                String(CharArray(level * 5)).replace('\u0000', ' '),
                mProject!!.name
            )
        }

        override fun onClick(view: View) {
            setSelectedProject(mProject!!)
        }

        init {
            itemView.setOnClickListener(this)
            mNameTextView = itemView.findViewById(R.id.project_name)
        }
    }

    internal inner class ProjectItem(
        var Project: Project,
        var Level: Int,
        var Subprojects: List<Project>
    )

    private inner class ProjectAdapter : RecyclerView.Adapter<ProjectHolder>() {
        private val mProjects: MutableList<ProjectItem> = ArrayList()
        override fun getItemCount(): Int {
            return mProjects.size
        }

        override fun onBindViewHolder(holder: ProjectHolder, position: Int) {
            val projectItem = mProjects[position]
            holder.bind(projectItem.Project, projectItem.Level)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProjectHolder {
            val layoutInflater = LayoutInflater.from(context)
            return ProjectHolder(layoutInflater, parent)
        }

        fun setItems(projects: List<Project>?, filter: String) {
            var filterString = filter
            mProjects.clear()

            val sorted = projects!!.sortedWith(compareBy {
                if (!it.fullName.isNullOrBlank()) it.fullName else ProjectHelper.getFullName(
                    it,
                    projects
                )
            })

            val result: MutableList<ProjectItem> = ArrayList()
            for (i in sorted.indices) {
                if (sorted[i].parentId == null) {
                    fillProjects(result, sorted[i], 0, sorted)
                }
            }
            var index = 0
            if (filterString.isNotEmpty()) {
                filterString = filterString.toLowerCase(Locale.getDefault())
            }
            for (i in result.indices) {
                val (id, name) = result[i].Project
                var has = hasFilter(filterString, name.toLowerCase(Locale.getDefault()))
                if (!has) {
                    val subs = result[i].Subprojects
                    for (j in subs.indices) {
                        val subitem = subs[j]
                        has = subitem.parentId != null && subitem.parentId == id && hasFilter(
                            filterString,
                            subitem.name.toLowerCase(Locale.getDefault())
                        )
                        if (has) {
                            break
                        }
                    }
                }
                if (has) {
                    mProjects.add(index++, result[i])
                }
            }
            notifyDataSetChanged()
        }

        private fun hasFilter(pattern: String, name: String): Boolean {
            val filters = pattern.split(" ".toRegex()).toTypedArray()
            if (filters.size > 2) {
                for (filter in filters) {
                    if (name.contains(filter)) {
                        return true
                    }
                }
            } else if (filters.isNotEmpty()) {
                return name.contains(filters[0])
            }
            return false
        }

        private fun fillProjects(
            result: MutableList<ProjectItem>,
            item: Project,
            level: Int,
            projects: List<Project>?
        ) {
            if (level > MAX_PARENT_LEVEL) {
                return
            }
            val subs: MutableList<Project> = ArrayList()
            result.add(ProjectItem(item, level, subs))
            for (subItem in projects!!) {
                if (subItem.parentId != null && subItem.parentId == item.id) {
                    subs.add(subItem)
                    fillProjects(result, subItem, level + 1, projects)
                }
            }
        }
    }

    companion object {
        private val ARG_PROJECT_ID = ProjectSelectionDialogFragment::class.java.name + ".PROJECT_ID"
        private const val MAX_PARENT_LEVEL = 128
        fun newInstance(project: Project?): ProjectSelectionDialogFragment {
            return newInstance(project?.id)
        }

        fun newInstance(projectId: Int?): ProjectSelectionDialogFragment {
            val fragment = ProjectSelectionDialogFragment()
            val args = Bundle()
            if (projectId != null && projectId > 0) {
                args.putInt(ARG_PROJECT_ID, projectId)
            }
            fragment.arguments = args
            return fragment
        }
    }
}
