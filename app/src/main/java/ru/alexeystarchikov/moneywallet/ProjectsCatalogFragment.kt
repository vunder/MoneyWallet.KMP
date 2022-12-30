package ru.alexeystarchikov.moneywallet

import android.app.Dialog
import android.os.Bundle
import android.view.*
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.SearchView
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.FragmentCatalogsProjectsBinding
import ru.alexeystarchikov.moneywallet.databinding.ProjectItemMenuBinding
import ru.alexeystarchikov.moneywallet.dialogs.ProjectDialogFragment
import ru.alexeystarchikov.moneywallet.helpers.changeSearchViewTextColor
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import java.util.*
import javax.inject.Inject

class ProjectsCatalogFragment : FragmentBase(), MenuProvider {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: ProjectsViewModel? = null
    private var _binding: FragmentCatalogsProjectsBinding? = null
    private val binding get() = _binding!!
    private var _currentId: UUID? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(
            requireActivity(),
            viewModelFactory
        )[ProjectsViewModel::class.java]
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // Inflate the layout for this fragment
        _binding = FragmentCatalogsProjectsBinding.inflate(inflater, container, false)
        binding.projectRecyclerView.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = ProjectsAdapter { project ->
                requireActivity().supportFragmentManager.let {
                    ProjectMenuBottomSheetFragment.newInstance(project).apply {
                        onEdit = ::edit
                        onDelete = ::delete
                        show(it, tag)
                    }
                }
            }
            addOnScrollListener(object : RecyclerView.OnScrollListener() {
                override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                    if (newState == RecyclerView.SCROLL_STATE_IDLE)
                        binding.projectsAddProject.show()
                    super.onScrollStateChanged(recyclerView, newState)
                }

                override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                    if (dy > 0 || dy < 0 && _binding?.projectsAddProject?.isShown == true)
                        binding.projectsAddProject.hide()
                }
            })
        }
        binding.projectsAddProject.setOnClickListener {
            lifecycleScope.launch {
                ProjectDialogFragment.edit(parentFragmentManager, emptyGuid()).collect()
            }
        }
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        requireActivity().addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.RESUMED)
        val adapter = binding.projectRecyclerView.adapter as? ProjectsAdapter
        if (adapter != null) {
            lifecycleScope.launchWhenStarted {
                viewModel!!.projectsTree.collect {
                    adapter.submitList(it)
                    if (_currentId != null) {
                        binding.projectRecyclerView.smoothScrollToPosition(it.indexOfFirst { p -> p.id == _currentId })
                        _currentId = null
                    }
                }
            }
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.menu_catalogs_receivers, menu)
        val searchView = menu.findItem(R.id.account_details_menu_search).actionView as SearchView
        requireContext().changeSearchViewTextColor(searchView)

        lifecycleScope.launchWhenStarted {
            searchView.collectLatestChange { viewModel!!.setQuery(it) }
        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        return false
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun edit(project: Project) {
        lifecycleScope.launch {
            ProjectDialogFragment.edit(parentFragmentManager, project.id)
                .collect { _currentId = it?.id }
        }
    }

    private fun delete(project: Project) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.project_delete_title)
            .setMessage(getString(R.string.project_delete_message, project.name.trim()))
            .setNegativeButton(R.string.dialog_no, null)
            .setPositiveButton(R.string.project_delete_button_yes) { _, _ ->
                viewModel?.delete(project)
            }
            .setCancelable(true)
            .show()
    }

    private class ProjectHolder(
        inflater: LayoutInflater,
        parent: ViewGroup?,
        onContextMenuHandler: (Project) -> Unit
    ) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_project, parent, false)) {
        private val mNameTextView: TextView = itemView.findViewById(R.id.project_name)
        private lateinit var project: Project

        fun bind(project: Project) {
            this.project = project
            mNameTextView.text = project.name
        }

        init {
            itemView.setOnCreateContextMenuListener { _, _, _ -> onContextMenuHandler(project) }
        }
    }

    private class ProjectsAdapter(
        private val onContextMenuHandler: (Project) -> Unit
    ) : ListAdapter<Project, ProjectHolder>(callback) {
        companion object {
            val callback = object : DiffUtil.ItemCallback<Project>() {
                override fun areItemsTheSame(oldItem: Project, newItem: Project) =
                    oldItem.id == newItem.id

                override fun areContentsTheSame(oldItem: Project, newItem: Project) =
                    oldItem.name == newItem.name
                            && oldItem.description == newItem.description
                            && oldItem.fullName == newItem.fullName
                            && oldItem.parentId == newItem.parentId
            }
        }

        override fun onBindViewHolder(holder: ProjectHolder, position: Int) {
            val project = currentList[position]
            holder.bind(project)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProjectHolder {
            val layoutInflater = LayoutInflater.from(parent.context)
            return ProjectHolder(layoutInflater, parent, onContextMenuHandler)
        }
    }

    class ProjectMenuBottomSheetFragment(
        private val project: Project
    ) : BottomSheetDialogFragment() {
        var onEdit: ((Project) -> Unit)? = null
        var onDelete: ((Project) -> Unit)? = null

        override fun getTheme(): Int = R.style.BottomSheetDialogTheme

        override fun onCreateDialog(savedInstanceState: Bundle?): Dialog =
            BottomSheetDialog(requireContext(), theme)

        override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?
        ): View {
            val binding = ProjectItemMenuBinding.inflate(inflater, container, false)

            binding.name.text = project.name
            binding.edit.setOnClickListener { invoke(onEdit) }
            binding.delete.setOnClickListener { invoke(onDelete) }

            return binding.root
        }

        private fun invoke(function: ((Project) -> Unit)?) {
            lifecycleScope.launch {
                delay(200)
                function?.invoke(project)
                dismissAllowingStateLoss()
            }
        }

        companion object {
            fun newInstance(project: Project) = ProjectMenuBottomSheetFragment(project)
        }
    }

    companion object {
        fun newInstance(): ProjectsCatalogFragment =
            ProjectsCatalogFragment()
    }
}
