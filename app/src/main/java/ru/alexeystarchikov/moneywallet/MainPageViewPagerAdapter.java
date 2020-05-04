package ru.alexeystarchikov.moneywallet;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import ru.alexeystarchikov.moneywallet.Accounts.AccountListFragment;
import ru.alexeystarchikov.moneywallet.Budgets.BudgetListFragment;

public class MainPageViewPagerAdapter extends FragmentStateAdapter {
    MainPageViewPagerAdapter(FragmentActivity fa) {
        super(fa);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position){
            case 0:
                return ReviewFragment.newInstance();
            case 1:
                return AccountListFragment.newInstance();
            case 2:
                return ScheduledTransactionListFragment.newInstance();
            case 3:
                return BudgetListFragment.newInstance();
        }
        return ReviewFragment.newInstance();
    }

    @Override
    public int getItemCount() {
        return 4;
    }
}
