package ru.alexeystarchikov.moneywallet

import android.content.DialogInterface
import android.os.Bundle
import android.view.*
import android.view.ContextMenu.ContextMenuInfo
import android.view.View.OnCreateContextMenuListener
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.reactivex.rxjava3.disposables.CompositeDisposable
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectDialogFragment
import ru.alexeystarchikov.moneywallet.ViewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.databinding.FragmentCatalogsProjectsBinding
import ru.alexeystarchikov.moneywallet.models.Project
import java.util.*
import javax.inject.Inject

class ProjectsCatalogFragment : Fragment() {
    @Inject
    lateinit var viewModelFactory: ViewModelProvider.Factory

    private var viewModel: ProjectsViewModel? = null
    private var binding: FragmentCatalogsProjectsBinding? = null
    private val mCompositeDisposable = CompositeDisposable()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        viewModel = ViewModelProvider(requireActivity(), viewModelFactory).get(ProjectsViewModel::class.java)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?,
                              savedInstanceState: Bundle?): View? {
        // Inflate the layout for this fragment
        binding = FragmentCatalogsProjectsBinding.inflate(inflater, container, false)
        binding?.projectRecyclerView?.layoutManager = LinearLayoutManager(context)
        val adapter = ProjectsAdapter()
        binding?.projectRecyclerView?.adapter = adapter
        binding?.projectRecyclerView?.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_IDLE)
                    binding?.projectsAddProject?.show()
                super.onScrollStateChanged(recyclerView, newState)
            }

            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                if (dy > 0 || dy < 0 && binding?.projectsAddProject?.isShown == true)
                    binding?.projectsAddProject?.hide()
            }
        })
        binding?.projectsAddProject?.setOnClickListener {
            mCompositeDisposable.add(ProjectDialogFragment.edit(parentFragmentManager, 0).subscribe())
        }
        return binding?.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val adapter = binding?.projectRecyclerView?.adapter as? ProjectsAdapter
        if (adapter != null) {
            viewModel!!.projectsTree().observe(viewLifecycleOwner, { projects: List<Project>? -> adapter.setItems(projects) })
        }
    }

    override fun onDestroyView() {
        binding = null
        super.onDestroyView()
    }

    override fun onDestroy() {
        mCompositeDisposable.dispose()
        super.onDestroy()
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        val adapter = binding?.projectRecyclerView?.adapter as? ProjectsAdapter
                ?: return super.onContextItemSelected(item)
        try {
            val position = adapter.position
            if (position >= 0) {
                val project = adapter.mProjects[position]
                when (item.itemId) {
                    R.id.project_item_menu_edit -> {
                        mCompositeDisposable.add(ProjectDialogFragment.edit(parentFragmentManager, project.id).subscribe())
                        return true
                    }
                    R.id.project_item_menu_delete -> {
                        if (context != null) {
                            AlertDialog.Builder(requireContext())
                                    .setTitle(R.string.project_delete_title)
                                    .setMessage(getString(R.string.project_delete_message, project.name))
                                    .setNegativeButton(R.string.dialog_no, null)
                                    .setPositiveButton(R.string.project_delete_button_yes) { _: DialogInterface?, _: Int -> viewModel!!.delete(project) }
                                    .setCancelable(true)
                                    .show()
                        }
                        return true
                    }
                }
            }
        } catch (ignored: Exception) {
        }
        return super.onContextItemSelected(item)
    }

    private inner class ProjectHolder(inflater: LayoutInflater, parent: ViewGroup?) : RecyclerView.ViewHolder(inflater.inflate(R.layout.list_item_project, parent, false)), OnCreateContextMenuListener {
        private val mNameTextView: TextView

        fun bind(project: Project?) {
            if (project != null) {
                mNameTextView.text = project.name
            }
        }

        override fun onCreateContextMenu(contextMenu: ContextMenu?, view: View?, contextMenuInfo: ContextMenuInfo?) {
            if (activity != null) {
                val inflater = activity!!.menuInflater
                inflater.inflate(R.menu.context_menu_project_item, contextMenu)
            }
        }

        init {
            itemView.setOnCreateContextMenuListener(this)
            mNameTextView = itemView.findViewById(R.id.project_name)
        }
    }

    private inner class ProjectsAdapter : RecyclerView.Adapter<ProjectHolder>() {
        val mProjects: MutableList<Project> = ArrayList()
        var position = 0
        override fun getItemCount(): Int {
            return mProjects.size
        }

        override fun onBindViewHolder(holder: ProjectHolder, position: Int) {
            val project = mProjects[position]
            holder.bind(project)
            holder.itemView.setOnLongClickListener {
                this.position = holder.bindingAdapterPosition
                false
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProjectHolder {
            val layoutInflater = LayoutInflater.from(context)
            return ProjectHolder(layoutInflater, parent)
        }

        fun setItems(projects: List<Project>?) {
//            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new MyDiffCallback(categories, mProjects));
//            diffResult.dispatchUpdatesTo(this);
            mProjects.clear()
            mProjects.addAll(projects!!)
            notifyDataSetChanged()
        } //        private class MyDiffCallback extends DiffUtil.Callback {
        //
        //            List<Project> mOldItems;
        //            List<Project> mNewItems;
        //
        //            MyDiffCallback(List<Project> newPersons, List<Project> oldPersons) {
        //                this.mNewItems = newPersons;
        //                this.mOldItems = oldPersons;
        //            }
        //
        //            @Override
        //            public int getOldListSize() {
        //                return mOldItems != null ? mOldItems.size() : 0;
        //            }
        //
        //            @Override
        //            public int getNewListSize() {
        //                return mNewItems != null ? mNewItems.size() : 0;
        //            }
        //
        //            @Override
        //            public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
        //                return mOldItems.get(oldItemPosition).getId() == mNewItems.get(newItemPosition).getId();
        //            }
        //
        //            @Override
        //            public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
        //                return mOldItems.get(oldItemPosition).getName()
        //                        .equals(mNewItems.get(newItemPosition).getName());
        //            }
        //
        //            @Nullable
        //            @Override
        //            public Object getChangePayload(int oldItemPosition, int newItemPosition) {
        //                //you can return particular field for changed item.
        //                return super.getChangePayload(oldItemPosition, newItemPosition);
        //            }
        //
        //        }
    }

    companion object {
        fun newInstance(): ProjectsCatalogFragment {
            val fragment = ProjectsCatalogFragment()
            val args = Bundle()
            //        args.putInt(ARG_ACCOUNT_ID, accountId);
            fragment.arguments = args
            return fragment
        }
    }
}
