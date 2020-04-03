package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

public class LinkEditFragment extends Fragment {
    public static LinkEditFragment newInstance() {
        LinkEditFragment fragment = new LinkEditFragment();
        Bundle args = new Bundle();
        fragment.setArguments(args);
        return fragment;
    }
}
