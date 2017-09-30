package ru.alexeystarchikov.moneywallet;

import android.arch.persistence.room.Room;
import android.content.Intent;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.support.annotation.NonNull;
import android.support.design.widget.BottomNavigationView;
import android.support.v4.app.Fragment;
import android.support.v4.app.FragmentManager;
import android.support.v4.app.FragmentTransaction;
import android.support.v7.app.AppCompatActivity;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;

import java.util.List;

import ru.alexeystarchikov.moneywallet.Dao.ChangelogDatabase;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.VersionChange;

public class MainActivity extends AppCompatActivity {

    private boolean changeCurrentTap(int id) {
        switch (id) {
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView navigation = (BottomNavigationView) findViewById(R.id.main_navigation);
        navigation.setOnNavigationItemSelectedListener(new BottomNavigationView.OnNavigationItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                return changeCurrentTap(item.getItemId());
            }
        });

        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey("chapter")) {
                changeCurrentTap(savedInstanceState.getInt("chapter"));
            }
        }
        if (getSupportFragmentManager().getBackStackEntryCount() == 0) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .add(R.id.fragment_container_main, ReviewFragment.newInstance())
                    .commit();
        }
    }

    @Override
    public void onSaveInstanceState(Bundle outState, PersistableBundle outPersistentState) {
        super.onSaveInstanceState(outState, outPersistentState);
//        FragmentManager fm = getSupportFragmentManager();
//        int i = fm.getBackStackEntryCount();
//        List<Fragment> fl = fm.getFragments();
//        if (fl.get(0).getClass() == ReviewFragment.class) {
//            outState.putInt("chapter", R.id.main_navigation_review);
//        } else if (fl.get(0).getClass() == AccountListFragment.class) {
//            outState.putInt("chapter", R.id.main_navigation_accounts);
//        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_top_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.main_top_menu_currencies) {
            Intent currenciesIntent = new Intent(this, CurrencyListActivity.class);
            startActivity(currenciesIntent);
            return true;
        } else {
            return super.onOptionsItemSelected(item);
        }
    }
}
