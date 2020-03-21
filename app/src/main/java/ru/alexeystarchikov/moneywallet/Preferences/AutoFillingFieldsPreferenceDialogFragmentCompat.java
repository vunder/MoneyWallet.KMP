package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;
import android.view.View;

import androidx.preference.DialogPreference;
import androidx.preference.PreferenceDialogFragmentCompat;

import butterknife.ButterKnife;
import butterknife.Unbinder;

public class AutoFillingFieldsPreferenceDialogFragmentCompat extends PreferenceDialogFragmentCompat {
    static AutoFillingFieldsPreferenceDialogFragmentCompat newInstance(String key) {
        final AutoFillingFieldsPreferenceDialogFragmentCompat fragment = new AutoFillingFieldsPreferenceDialogFragmentCompat();
        final Bundle b = new Bundle(1);
        b.putString(ARG_KEY, key);
        fragment.setArguments(b);

        return fragment;
    }

    private Unbinder unbinder;

    @Override
    protected void onBindDialogView(View view) {
        super.onBindDialogView(view);

        unbinder = ButterKnife.bind(this, view);

        DialogPreference preference = getPreference();
        if (preference instanceof AutoFillingFieldsPreference) {
            AutoFillingFieldsPreference fieldsPreference = (AutoFillingFieldsPreference) preference;
            setCurrentState(fieldsPreference.getValue());
        }
    }

    @Override
    public void onDestroyView() {
        unbinder.unbind();
        super.onDestroyView();
    }

    @Override
    public void onDialogClosed(boolean positiveResult) {
        if (positiveResult) {
            DialogPreference preference = getPreference();
            if (preference instanceof AutoFillingFieldsPreference) {
                AutoFillingFieldsPreference fieldsPreference = (AutoFillingFieldsPreference) preference;
                String value = getCurrentState();
                if (fieldsPreference.callChangeListener(value)) {
                    fieldsPreference.setValue(value);
                }
            }
        }
    }

    private String getCurrentState() {
        return null;
    }

    private void setCurrentState(String value) {

    }
}
