package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.widget.AppCompatCheckBox
import androidx.appcompat.widget.AppCompatTextView
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import io.reactivex.rxjava3.disposables.CompositeDisposable
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogProjectSelectionBinding
import ru.alexeystarchikov.moneywallet.databinding.ListItemSelectableProjectBinding
import ru.alexeystarchikov.moneywallet.helpers.collectLatestChange
import ru.alexeystarchikov.moneywallet.models.Project
import java.util.regex.Pattern
import javax.inject.Inject
import kotlin.collections.ArrayList

class BudgetProjectSelectionDialogFragment : DialogFragment() {
    private var mSelectionDialogListener: ((List<Project?>) -> Unit)? = null
    private var mAdapter: ProjectAdapter? = null
    private var mProjects: List<Project?> = ArrayList()
    private val mCompositeDisposable = CompositeDisposable()

    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    fun setOnBudgetProjectSelectionDialogListener(listener: ((List<Project?>) -> Unit)?) {
        mSelectionDialogListener = listener
    }

    private fun raiseSelection(projects: List<Project?>) {
        mSelectionDialogListener?.invoke(projects)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (activity?.application as App).appComponent.inject(this)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val binding = DialogProjectSelectionBinding.inflate(LayoutInflater.from(context))
        setupDialog(binding, (savedInstanceState ?: arguments)!!)
        return AlertDialog.Builder(requireContext())
            .setCancelable(true)
            .setView(binding.root)
            .setPositiveButton(R.string.dialog_ok) { dialogInterface: DialogInterface, _: Int ->
                val projects: MutableList<Project?> = ArrayList()
                if (mAdapter!!.selected.size != (mProjects.size + 1)) {
                    if (mAdapter!!.selected.contains(null)) {
                        projects.add(null)
                    }
                    for (project in mProjects) {
                        if (mAdapter!!.selected.contains(project!!.id)) {
                            projects.add(project)
                        }
                    }
                }
                raiseSelection(projects)
                dialogInterface.dismiss()
            }
            .setNegativeButton(R.string.dialog_cancel) { dialogInterface: DialogInterface, _: Int -> dialogInterface.cancel() }
            .create()
    }

    override fun onDestroy() {
        mCompositeDisposable.dispose()
        super.onDestroy()
    }

    private fun setupDialog(binding: DialogProjectSelectionBinding, bundle: Bundle) {
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        val ids: MutableList<Int?> = ArrayList()
        if (bundle.containsKey(ARG_PROJECTS)) {
            val stringIds = bundle.getString(ARG_PROJECTS, "").split(Pattern.quote(",").toRegex())
                .toTypedArray()
            for (stringId in stringIds) {
                ids.add(if (stringId == "null") null else stringId.toInt())
            }
        }
        mAdapter = ProjectAdapter(ids)
        binding.recyclerView.adapter = mAdapter
        mDatabase
            .projectDao
            .all
            .observe(this, { projects ->
                if (ids.isEmpty()) {
                    ids.add(null)
                    ids.addAll(projects?.map { it.id } ?: emptyList())
                }
                mProjects = projects
                mAdapter!!.setItems(mProjects)
            })
        lifecycleScope.launchWhenStarted {
            binding.searchView.collectLatestChange(::queryProjects)
        }
        binding.checkAll.setOnClickListener {
            mAdapter?.selected?.clear()
            mAdapter?.selected?.addAll(mAdapter!!.projects.map { it?.id })
            mAdapter?.notifyDataSetChanged()
        }
        binding.uncheckAll.setOnClickListener {
            mAdapter?.selected?.clear()
            mAdapter?.notifyDataSetChanged()
        }
    }

    private fun queryProjects(searchText: String) {
        mDatabase
            .projectDao
            .getAll(searchText)
            .observe(this, { mAdapter!!.setItems(it) })
    }

    private interface ProjectListener {
        fun onCheckProject(project: Project?)
        fun onUncheckProject(project: Project?)
    }

    private inner class ProjectHolder(inflater: LayoutInflater, parent: ViewGroup) :
        RecyclerView.ViewHolder(
            ListItemSelectableProjectBinding.inflate(
                inflater,
                parent,
                false
            ).root
        ), View.OnClickListener {
        private var mProject: Project? = null
        private var mSelected = false
        private val mNameTextView: TextView = itemView.findViewById(R.id.project_name)
        private val mCheckBox: CheckBox = itemView.findViewById(R.id.project_selector)
        private var mListener: ProjectListener? = null

        fun bind(project: Project?, selected: Boolean, listener: ProjectListener?) {
            mProject = project
            mSelected = selected
            mListener = listener
            mNameTextView.text =
                if (project != null) project.fullName else getString(R.string.budget_projects_empty)
            mNameTextView.setOnClickListener(this)
            mCheckBox.isChecked = selected
            mCheckBox.setOnClickListener(this)
            itemView.setOnClickListener {
                if (mSelected) {
                    mListener?.onCheckProject(mProject)
                } else {
                    mListener?.onUncheckProject(mProject)
                }
            }
        }

        fun unbind() {
            itemView.setOnClickListener(null)
            mNameTextView.setOnClickListener(null)
            mCheckBox.setOnClickListener(null)
        }

        override fun onClick(view: View) {
            if (view.javaClass == AppCompatTextView::class.java) {
                mSelected = !mSelected
                mCheckBox.isChecked = mSelected
                itemView.performClick()
            } else if (view.javaClass == AppCompatCheckBox::class.java) {
                mSelected = mCheckBox.isChecked
                itemView.performClick()
            }
        }

    }

    private inner class ProjectAdapter(private val mSelected: MutableList<Int?>) :
        RecyclerView.Adapter<ProjectHolder>() {
        private val mProjects: MutableList<Project?> = ArrayList()

        override fun getItemCount(): Int {
            return mProjects.size
        }

        override fun onBindViewHolder(holder: ProjectHolder, position: Int) {
            val project = mProjects[position]
            holder.bind(
                project,
                mSelected.contains(project?.id),
                object : ProjectListener {
                    override fun onCheckProject(project: Project?) {
                        val value = project?.id
                        if (!mSelected.contains(value)) mSelected.add(value)
                    }

                    override fun onUncheckProject(project: Project?) {
                        val value = project?.id
                        if (mSelected.contains(value)) mSelected.remove(value)
                    }
                }
            )
        }

        override fun onViewRecycled(holder: ProjectHolder) {
            holder.itemView.setOnClickListener(null)
            holder.unbind()
            super.onViewRecycled(holder)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProjectHolder {
            val layoutInflater = LayoutInflater.from(context)
            return ProjectHolder(layoutInflater, parent)
        }

        fun setItems(projects: List<Project?>) {
            mProjects.clear()
            mProjects.add(null)
            mProjects.addAll(projects)
            notifyDataSetChanged()
        }

        val selected: MutableList<Int?>
            get() = mSelected

        val projects: List<Project?>
            get() = mProjects
    }

    companion object {
        private val ARG_PROJECTS =
            BudgetProjectSelectionDialogFragment::class.java.name + ".PROJECTS"

        fun newInstance(projects: List<Project?>): BudgetProjectSelectionDialogFragment {
            val fragment = BudgetProjectSelectionDialogFragment()
            val args = Bundle()
            if (projects.isNotEmpty()) {
                args.putString(ARG_PROJECTS, projects.joinToString(",") {
                    it?.id?.toString() ?: "null"
                })
            }
            fragment.arguments = args
            return fragment
        }
    }
}
