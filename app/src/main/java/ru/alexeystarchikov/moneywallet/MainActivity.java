package ru.alexeystarchikov.moneywallet;

import android.arch.persistence.room.Room;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.design.widget.BottomNavigationView;
import android.support.v4.app.FragmentTransaction;
import android.support.v7.app.AppCompatActivity;
import android.view.MenuItem;

import ru.alexeystarchikov.moneywallet.Dao.ChangelogDatabase;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView.OnNavigationItemSelectedListener mOnNavigationItemSelectedListener
            = new BottomNavigationView.OnNavigationItemSelectedListener() {

        @Override
        public boolean onNavigationItemSelected(@NonNull MenuItem item) {
            switch (item.getItemId()) {
                case R.id.main_navigation_review:
                    getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragment_container_main, ReviewFragment.newInstance())
                            .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                            .commit();
                    return true;
                case R.id.main_navigation_accounts:
                    getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragment_container_main, AccountListFragment.newInstance())
                            .setTransition(FragmentTransaction.TRANSIT_FRAGMENT_FADE)
                            .commit();
                    return true;
            }
            return false;
        }

    };

    private ChangelogDatabase db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        db = ChangelogDatabase.getInstance(getApplicationContext());

        BottomNavigationView navigation = (BottomNavigationView) findViewById(R.id.main_navigation);
        navigation.setOnNavigationItemSelectedListener(mOnNavigationItemSelectedListener);

        getSupportFragmentManager()
                .beginTransaction()
                .add(R.id.fragment_container_main, ReviewFragment.newInstance())
                .commit();
    }
}
