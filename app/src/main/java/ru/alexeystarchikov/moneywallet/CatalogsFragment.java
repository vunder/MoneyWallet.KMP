package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import androidx.viewpager2.widget.ViewPager2;

import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class CatalogsFragment extends Fragment {

    public static CatalogsFragment newInstance() {
        CatalogsFragment fragment = new CatalogsFragment();
        Bundle args = new Bundle();
//        args.putInt(ARG_ACCOUNT_ID, accountId);
        fragment.setArguments(args);
        return fragment;
    }

    public CatalogsFragment() {
        // Required empty public constructor
    }

    @Inject
    MoneyWalletDatabase mDatabase;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
//            mViewModel = new ViewModelProvider(getActivity(), mViewModelFactory).get(AccountDetailsViewModel.class);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        setHasOptionsMenu(true);
        // Inflate the layout for this fragment
        View view = inflater.inflate(R.layout.fragment_catalogs, container, false);

        ViewPager2 viewPager = view.findViewById(R.id.viewpager);
        if (getActivity() != null) {
            viewPager.setAdapter(new FragmentStateAdapter(getActivity()) {
                @NonNull
                @Override
                public Fragment createFragment(int position) {
                    switch (position) {
                        case 0:
                            return ReceiversCatalogFragment.newInstance();
                        case 1:
                            return CategoriesCatalogFragment.newInstance();
                        case 2:
                            return ProjectsCatalogFragment.newInstance();
                    }
                    return ReceiversCatalogFragment.newInstance();
                }

                @Override
                public int getItemCount() {
                    return 3;
                }
            });
        }

        TabLayout tabLayout = view.findViewById(R.id.tabs);
        new TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> {
                    switch (position) {
                        case 0:
                            tab.setText(R.string.catalogs_receivers);
                            break;
                        case 1:
                            tab.setText(R.string.catalogs_categories);
                            break;
                        case 2:
                            tab.setText(R.string.catalogs_projects);
                            break;
                    }
                }
        ).attach();

        return view;
    }
}
