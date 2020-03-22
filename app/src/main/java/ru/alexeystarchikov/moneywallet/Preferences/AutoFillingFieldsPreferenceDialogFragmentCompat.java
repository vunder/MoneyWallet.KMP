package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.CheckBox;

import androidx.preference.DialogPreference;
import androidx.preference.PreferenceDialogFragmentCompat;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.R;

public class AutoFillingFieldsPreferenceDialogFragmentCompat extends PreferenceDialogFragmentCompat {
    private static final String ALL_FIELDS = "AllFields";
    private static final String ACCOUNT_FIELD = "Account";
    private static final String AMOUNT_FIELD = "Amount";
    private static final String CATEGORY_FIELD = "Category";
    private static final String PROJECT_FIELD = "Project";
    private static final String CONTACT_FIELD = "Constact";
    private static final String MEMO_FIELD = "Memo";
    private static final String SPLITS_FIELD = "Splits";

    static AutoFillingFieldsPreferenceDialogFragmentCompat newInstance(String key) {
        final AutoFillingFieldsPreferenceDialogFragmentCompat fragment = new AutoFillingFieldsPreferenceDialogFragmentCompat();
        final Bundle b = new Bundle(1);
        b.putString(ARG_KEY, key);
        fragment.setArguments(b);

        return fragment;
    }

    private Unbinder unbinder;

    @BindView(R.id.all)
    CheckBox allCheckBox;
    @BindView(R.id.account)
    CheckBox accountCheckBox;
    @BindView(R.id.amount)
    CheckBox amountCheckBox;
    @BindView(R.id.category)
    CheckBox categoryCheckBox;
    @BindView(R.id.project)
    CheckBox projectCheckBox;
    @BindView(R.id.contact)
    CheckBox contactCheckBox;
    @BindView(R.id.memo)
    CheckBox memoCheckBox;
    @BindView(R.id.splits)
    CheckBox splitsCheckBox;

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

    @OnCheckedChanged(R.id.all)
    void allChecked(boolean checked) {
        accountCheckBox.setEnabled(!checked);
        amountCheckBox.setEnabled(!checked);
        categoryCheckBox.setEnabled(!checked);
        projectCheckBox.setEnabled(!checked);
        contactCheckBox.setEnabled(!checked);
        memoCheckBox.setEnabled(!checked);
        splitsCheckBox.setEnabled(!checked);
    }

    private String getCurrentState() {
        Set<String> checked = new HashSet<>();
        if (allCheckBox.isChecked())
            checked.add(ALL_FIELDS);
        if (accountCheckBox.isChecked())
            checked.add(ACCOUNT_FIELD);
        if (amountCheckBox.isChecked())
            checked.add(AMOUNT_FIELD);
        if (categoryCheckBox.isChecked())
            checked.add(CATEGORY_FIELD);
        if (projectCheckBox.isChecked())
            checked.add(PROJECT_FIELD);
        if (contactCheckBox.isChecked())
            checked.add(CONTACT_FIELD);
        if (memoCheckBox.isChecked())
            checked.add(MEMO_FIELD);
        if (splitsCheckBox.isChecked())
            checked.add(SPLITS_FIELD);

        return TextUtils.join(",", checked);
    }

    private void setCurrentState(String value) {
        Set<String> checked = value != null
                ? new HashSet<>(Arrays.asList(value.split(",")))
                : new HashSet<>();
        allCheckBox.setChecked(checked.isEmpty() || checked.contains(ALL_FIELDS));
        accountCheckBox.setChecked(checked.isEmpty() || checked.contains(ACCOUNT_FIELD));
        amountCheckBox.setChecked(checked.isEmpty() || checked.contains(AMOUNT_FIELD));
        categoryCheckBox.setChecked(checked.isEmpty() || checked.contains(CATEGORY_FIELD));
        projectCheckBox.setChecked(checked.isEmpty() || checked.contains(PROJECT_FIELD));
        contactCheckBox.setChecked(checked.isEmpty() || checked.contains(CONTACT_FIELD));
        memoCheckBox.setChecked(checked.isEmpty() || checked.contains(MEMO_FIELD));
        splitsCheckBox.setChecked(checked.isEmpty() || checked.contains(SPLITS_FIELD));
    }
}
