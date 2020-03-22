package ru.alexeystarchikov.moneywallet.Preferences;

import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;

import androidx.preference.DialogPreference;
import androidx.preference.PreferenceDialogFragmentCompat;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.helpers.AutoFillingFieldsHelper;

public class AutoFillingFieldsPreferenceDialogFragmentCompat extends PreferenceDialogFragmentCompat {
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

    private void setCurrentState(String value) {
        AutoFillingFieldsHelper helper = new AutoFillingFieldsHelper(value);
        allCheckBox.setChecked(helper.allFields());
        accountCheckBox.setChecked(helper.account());
        amountCheckBox.setChecked(helper.amount());
        categoryCheckBox.setChecked(helper.category());
        projectCheckBox.setChecked(helper.project());
        contactCheckBox.setChecked(helper.contact());
        memoCheckBox.setChecked(helper.memo());
        splitsCheckBox.setChecked(helper.splits());
    }

    private String getCurrentState() {
        AutoFillingFieldsHelper helper = new AutoFillingFieldsHelper();
        helper.setAllFields(allCheckBox.isChecked());
        helper.setAccount(accountCheckBox.isChecked());
        helper.setAmount(amountCheckBox.isChecked());
        helper.setCategory(categoryCheckBox.isChecked());
        helper.setProject(projectCheckBox.isChecked());
        helper.setContact(contactCheckBox.isChecked());
        helper.setMemo(memoCheckBox.isChecked());
        helper.setSplits(splitsCheckBox.isChecked());

        return helper.getState();
    }
}
