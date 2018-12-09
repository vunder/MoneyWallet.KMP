package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

public class CategoriesCatalogFragment extends Fragment {

    public static CategoriesCatalogFragment newInstance() {
        CategoriesCatalogFragment fragment = new CategoriesCatalogFragment();
        Bundle args = new Bundle();
//        args.putInt(ARG_ACCOUNT_ID, accountId);
        fragment.setArguments(args);
        return fragment;
    }

    public CategoriesCatalogFragment() {
        // Required empty public constructor
    }

}
