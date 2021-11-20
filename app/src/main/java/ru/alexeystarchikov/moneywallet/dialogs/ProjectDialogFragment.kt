package ru.alexeystarchikov.moneywallet.dialogs

import android.app.Activity
import android.app.Dialog
import android.content.DialogInterface
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import io.reactivex.rxjava3.core.Maybe
import io.reactivex.rxjava3.core.MaybeEmitter
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.annotations.Contract
import ru.alexeystarchikov.moneywallet.dao.MoneyWalletDatabase
import ru.alexeystarchikov.moneywallet.R
import ru.alexeystarchikov.moneywallet.viewModels.ProjectsViewModel
import ru.alexeystarchikov.moneywallet.dagger.App
import ru.alexeystarchikov.moneywallet.databinding.DialogProjectBinding
import ru.alexeystarchikov.moneywallet.eventbus.EventBus
import ru.alexeystarchikov.moneywallet.helpers.ProjectHelper.getFullName
import ru.alexeystarchikov.moneywallet.helpers.emptyGuid
import ru.alexeystarchikov.moneywallet.helpers.getUUID
import ru.alexeystarchikov.moneywallet.helpers.isNotEmpty
import ru.alexeystarchikov.moneywallet.helpers.putUUID
import ru.alexeystarchikov.moneywallet.models.Project
import ru.alexeystarchikov.moneywallet.rxExtensions.textChangesFlow
import ru.alexeystarchikov.moneywallet.services.notifications.EventQueue
import ru.alexeystarchikov.moneywallet.services.notifications.models.DataChangeNotification
import java.util.*
import javax.inject.Inject

class ProjectDialogFragment : DialogFragment() {
    private var mListener: ((Project?) -> Unit)? = null

    private fun setOnProjectDialogListener(listener: ((Project?) -> Unit)?) {
        mListener = listener
    }

    private fun raiseProject(project: Project?) {
        mListener?.invoke(project)
    }

    @Inject
    lateinit var mViewModelFactory: ViewModelProvider.Factory

    @Inject
    lateinit var mDatabase: MoneyWalletDatabase

    @Inject
    lateinit var eventBus: EventBus

    private var mId = emptyGuid()
    private var mViewModel: ProjectsViewModel? = null
    private var _binding: DialogProjectBinding? = null
    private val binding get() = _binding!!

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        (activity?.application as App).appComponent.inject(this)
        mViewModel = ViewModelProvider(
            requireActivity(),
            mViewModelFactory
        )[ProjectsViewModel::class.java]
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        _binding = DialogProjectBinding.inflate(LayoutInflater.from(context))
        mId = arguments?.getUUID(ARG_PROJECT_ID) ?: emptyGuid()
        if (mId.isNotEmpty()) {
            val project = mDatabase.projectDao[mId]
            binding.projectName.setText(project!!.name)
            binding.projectDescription.setText(project.description)
        }
        setupDialog()
        val dialog = AlertDialog.Builder(requireContext())
            .setCancelable(false)
            .setPositiveButton(R.string.dialog_save, null)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setTitle(if (mId.isNotEmpty()) R.string.project_edit_project else R.string.project_new_project)
            .setView(binding.root)
            .create()
        dialog.setOnShowListener { dialogInterface: DialogInterface ->
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener {
                raiseProject(null)
                dialogInterface.dismiss()
            }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val project = saveProject()
                if (project != null) {
                    raiseProject(project)
                    dialogInterface.dismiss()
                }
            }
        }
        dialog.setCanceledOnTouchOutside(false)

        return dialog
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        raiseProject(null)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private fun setupDialog() {
        binding.projectParentProject.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    binding.projectParentProjectLayout.error = null
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                }
            }
        lifecycleScope.launchWhenStarted {
            binding.projectName.textChangesFlow()
                .collectLatest { binding.projectName.error = null }
        }
        mViewModel!!.projectsTree().removeObservers(this)
        mViewModel!!.projectsTree().observe(this, { projects ->
            if (projects != null) {
                val p = projects.toMutableList<Project?>()
                p.add(0, null)
                val adapter = ProjectAdapter(
                    requireActivity(),
                    R.layout.list_item_simple_project,
                    R.id.project_name,
                    p
                )
                binding.projectParentProject.adapter = adapter
                binding.projectParentProject.isSelected = false
                if (mId.isNotEmpty()) {
                    var project = mDatabase.projectDao[mId]
                    if (project?.parentId != null) {
                        project = mDatabase.projectDao[project.parentId]
                        binding.projectParentProject.setSelection(p.indexOf(project))
                    }
                }
            }
        })
    }

    @Contract(pure = true)
    private fun saveProject(): Project? {
        val name = binding.projectName.text?.toString()
        if (name.isNullOrBlank()) {
            binding.projectName.error = getString(R.string.project_name_empty_error)
            return null
        } else {
            binding.projectName.error = null
        }
        val description = binding.projectDescription.text?.toString()
        val parentProject = binding.projectParentProject.selectedItem as? Project
        if (parentProject != null && parentProject.id == mId) {
            binding.projectParentProjectLayout.error =
                getString(R.string.project_same_subproject_error)
            return null
        } else {
            binding.projectParentProjectLayout.error = null
        }
        val project = if (mId.isNotEmpty()) {
            mDatabase.projectDao[mId]
        } else {
            Project(name, parentProject)
        }
        project!!.name = name
        if (parentProject != null) {
            val allProjects = mDatabase.projectDao.all()
            project.fullName = getFullName(project, allProjects)
            project.parentId = parentProject.id
        } else {
            project.fullName = name
            project.parentId = null
        }
        if (!description.isNullOrBlank()) {
            project.description = description
        } else {
            project.description = null
        }
        if (mId.isNotEmpty()) {
            mDatabase.projectDao.update(project)
        } else {
            mDatabase.projectDao.add(project)
        }
        eventBus.publish(
            EventQueue.DATA_CHANGE_NOTIFICATION_EVENT,
            DataChangeNotification("Project", project)
        )
        return project
    }

    private inner class ProjectAdapter(
        context: Activity,
        resourceId: Int,
        textViewId: Int,
        list: List<Project?>
    ) : ArrayAdapter<Project?>(context, resourceId, textViewId, list) {
        private val mInflater: LayoutInflater = context.layoutInflater

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            return getRowView(position, convertView, parent, true)
        }

        override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View {
            return getRowView(position, convertView, parent, false)
        }

        private fun getRowView(
            position: Int,
            convertView: View?,
            parent: ViewGroup,
            fullName: Boolean
        ): View {
            var view = convertView
            val holder: Holder
            if (view == null) {
                view =
                    mInflater.inflate(R.layout.list_item_simple_project_with_margins, parent, false)
                holder = Holder()
                holder.nameTextView = view.findViewById(R.id.project_name)
                view.tag = holder
            } else {
                holder = view.tag as Holder
            }
            val project = getItem(position)
            if (project != null) {
                if (fullName) {
                    holder.nameTextView!!.text = project.fullName
                } else {
                    holder.nameTextView!!.text = project.name
                }
            } else {
                holder.nameTextView!!.setText(R.string.EmptyText)
            }
            return view!!
        }

        private inner class Holder {
            var nameTextView: TextView? = null
        }

    }

    companion object {
        private val ARG_PROJECT_ID = ProjectDialogFragment::class.java.name + ".PROJECT_ID"

        fun edit(fragmentManager: FragmentManager?, projectId: UUID): Maybe<Project> =
            Maybe.create { source: MaybeEmitter<Project> ->
                ProjectDialogFragment().apply {
                    arguments = Bundle().apply {
                        putUUID(ARG_PROJECT_ID, projectId)
                    }
                    setOnProjectDialogListener { project ->
                        if (project != null) {
                            source.onSuccess(project)
                        } else {
                            source.onComplete()
                        }
                    }
                    show(fragmentManager!!, "ProjectEditDialog" + Date().time)
                }
            }
    }
}
