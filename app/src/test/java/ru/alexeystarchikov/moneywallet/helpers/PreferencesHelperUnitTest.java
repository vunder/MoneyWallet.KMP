package ru.alexeystarchikov.moneywallet.helpers;

import android.content.SharedPreferences;
import android.preference.PreferenceManager;

import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;
import org.powermock.api.mockito.PowerMockito;
import org.powermock.core.classloader.annotations.PrepareForTest;

@PrepareForTest(SharedPreferences.class)
public class PreferencesHelperUnitTest {
    private SharedPreferences mPreferences;

    @Before
    public void Setup() {
        mPreferences = Mockito.mock(SharedPreferences.class);
        PowerMockito.mockStatic(PreferenceManager.class);
        Mockito.when(PreferenceManager.getDefaultSharedPreferences(null)).thenReturn(mPreferences);
    }

    @Test
    public void reorderAccountList_should_not_change_list() {
//        PreferencesHelper.reorderAccountList(null, );
    }
}
