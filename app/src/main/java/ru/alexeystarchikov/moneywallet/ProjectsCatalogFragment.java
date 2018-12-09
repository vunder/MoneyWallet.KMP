package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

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

}
