package ru.alexeystarchikov.moneywallet.helpers;

import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

public class PreferencesHelperUnitTest {
    private SharedPreferences mPreferences;

    @Before
    public void Setup() {
        mPreferences = Mockito.mock(SharedPreferences.class);
    }

    @Test
    public void reorderAccountList_should_not_change_list() {
//        PreferencesHelper.reorderAccountList(null, );
    }
}
