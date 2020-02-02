package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.view.ContextMenu;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dialogs.ProjectDialogFragment;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.ViewModels.ProjectsViewModel;

public class ProjectsCatalogFragment extends Fragment {

    public static ProjectsCatalogFragment newInstance() {
        ProjectsCatalogFragment fragment = new ProjectsCatalogFragment();
        Bundle args = new Bundle();
//        args.putInt(ARG_ACCOUNT_ID, accountId);
        fragment.setArguments(args);
        return fragment;
    }

    public ProjectsCatalogFragment() {
        // Required empty public constructor
    }

    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private ProjectsViewModel mViewModel;
    private Unbinder mUnbinder;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();
    @BindView(R.id.project_recycler_view)
    RecyclerView mRecyclerView;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(ProjectsViewModel.class);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_catalogs_projects, container, false);

        mUnbinder = ButterKnife.bind(this, view);
        mRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        ProjectsAdapter adapter = new ProjectsAdapter();
        mRecyclerView.setAdapter(adapter);

        return view;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        ProjectsAdapter adapter = (ProjectsAdapter) mRecyclerView.getAdapter();
        if (adapter != null) {
            mViewModel.projectsTree().observe(getViewLifecycleOwner(), adapter::setItems);
        }
    }

    @Override
    public void onDestroyView() {
        if (mUnbinder != null) {
            mUnbinder.unbind();
        }
        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    @Override
    public boolean onContextItemSelected(@NonNull MenuItem item) {
        int position;
        ProjectsAdapter adapter = (ProjectsAdapter) mRecyclerView.getAdapter();
        if (adapter != null) {
            try {
                position = adapter.getPosition();
                if (position >= 0) {
                    Project project = adapter.mProjects.get(position);
                    switch (item.getItemId()) {
                        case R.id.project_item_menu_edit:
                            mCompositeDisposable.add(ProjectDialogFragment.edit(getFragmentManager(), project.getId()).subscribe());
                            return true;
                        case R.id.project_item_menu_delete:
                            if (getContext() != null) {
                                new AlertDialog.Builder(getContext())
                                        .setTitle(R.string.project_delete_title)
                                        .setMessage(getString(R.string.project_delete_message, project.getName()))
                                        .setNegativeButton(R.string.dialog_no, null)
                                        .setPositiveButton(R.string.project_delete_button_yes, (dialogInterface, what) -> mViewModel.delete(project))
                                        .setCancelable(true)
                                        .show();
                            }
                            return true;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                return super.onContextItemSelected(item);
            }
        }
        return super.onContextItemSelected(item);
    }

    @OnClick(R.id.projects_add_project)
    void addProject() {
        mCompositeDisposable.add(ProjectDialogFragment.edit(getFragmentManager(), 0).subscribe());
    }

    private class ProjectHolder extends RecyclerView.ViewHolder
            implements View.OnCreateContextMenuListener {

        private TextView mNameTextView;
        Project mProject;

        ProjectHolder(LayoutInflater inflater, ViewGroup parent) {
            super(inflater.inflate(R.layout.list_item_project, parent, false));

            itemView.setOnCreateContextMenuListener(this);
            mNameTextView = itemView.findViewById(R.id.project_name);
        }

        public void bind(Project project) {
            mProject = project;
            if (mProject != null) {
                mNameTextView.setText(mProject.getName());
            }
        }

        @Override
        public void onCreateContextMenu(ContextMenu contextMenu, View view, ContextMenu.ContextMenuInfo contextMenuInfo) {
            if (getActivity() != null) {
                MenuInflater inflater = getActivity().getMenuInflater();
                inflater.inflate(R.menu.context_menu_project_item, contextMenu);
            }
        }
    }

    private class ProjectsAdapter extends RecyclerView.Adapter<ProjectHolder> {
        private List<Project> mProjects = new ArrayList<>();
        private int mPosition;

        public int getPosition() {
            return mPosition;
        }

        public void setPosition(int value) {
            mPosition = value;
        }

        @Override
        public int getItemCount() {
            return mProjects.size();
        }

        @Override
        public void onBindViewHolder(@NonNull ProjectHolder holder, int position) {
            Project project = mProjects.get(position);
            holder.bind(project);
//            holder.itemView.setOnLongClickListener(v -> {
//                setPosition(holder.getAdapterPosition());
//                return false;
//            });
        }

        @NonNull
        @Override
        public ProjectHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LayoutInflater layoutInflater = LayoutInflater.from(getContext());
            ProjectHolder viewHolder = new ProjectHolder(layoutInflater, parent);
            viewHolder.itemView.setOnLongClickListener(v -> {
                setPosition(viewHolder.getAdapterPosition());
                return false;
            });
            return viewHolder;
        }

        void setItems(List<Project> projects) {
//            DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(new MyDiffCallback(categories, mProjects));
//            diffResult.dispatchUpdatesTo(this);
            mProjects.clear();
            mProjects.addAll(projects);
            notifyDataSetChanged();
        }

//        private class MyDiffCallback extends DiffUtil.Callback {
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
}
