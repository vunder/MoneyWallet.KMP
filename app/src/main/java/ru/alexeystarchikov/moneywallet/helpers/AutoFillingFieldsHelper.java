package ru.alexeystarchikov.moneywallet.helpers;

import android.text.TextUtils;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import ru.alexeystarchikov.moneywallet.StringUtils;

public class AutoFillingFieldsHelper {
    private static final String ALL_FIELDS = "AllFields";
    private static final String ACCOUNT_FIELD = "Account";
    private static final String AMOUNT_FIELD = "Amount";
    private static final String CATEGORY_FIELD = "Category";
    private static final String PROJECT_FIELD = "Project";
    private static final String CONTACT_FIELD = "Constact";
    private static final String MEMO_FIELD = "Memo";
    private static final String SPLITS_FIELD = "Splits";

    private boolean allFields;
    private boolean account;
    private boolean amount;
    private boolean category;
    private boolean project;
    private boolean contact;
    private boolean memo;
    private boolean splits;

    public AutoFillingFieldsHelper() {
    }

    public AutoFillingFieldsHelper(String value) {
        setState(value);
    }

    public String getState() {
        Set<String> checked = new HashSet<>();
        if (allFields)
            checked.add(ALL_FIELDS);
        if (account)
            checked.add(ACCOUNT_FIELD);
        if (amount)
            checked.add(AMOUNT_FIELD);
        if (category)
            checked.add(CATEGORY_FIELD);
        if (project)
            checked.add(PROJECT_FIELD);
        if (contact)
            checked.add(CONTACT_FIELD);
        if (memo)
            checked.add(MEMO_FIELD);
        if (splits)
            checked.add(SPLITS_FIELD);

        return TextUtils.join(",", checked);
    }

    public boolean allFields() {
        return allFields;
    }

    public void setAllFields(boolean value) {
        allFields = value;
    }

    public boolean account() {
        return account;
    }

    public void setAccount(boolean value) {
        account = value;
    }

    public boolean amount() {
        return amount;
    }

    public void setAmount(boolean value) {
        amount = value;
    }

    public boolean category() {
        return category;
    }

    public void setCategory(boolean value) {
        category = value;
    }

    public boolean project() {
        return project;
    }

    public void setProject(boolean value) {
        project = value;
    }

    public boolean contact() {
        return contact;
    }

    public void setContact(boolean value) {
        contact = value;
    }

    public boolean memo() {
        return memo;
    }

    public void setMemo(boolean value) {
        memo = value;
    }

    public boolean splits() {
        return splits;
    }

    public void setSplits(boolean value) {
        splits = value;
    }

    private void setState(String value) {
        Set<String> checked = StringUtils.isEmpty(value)
                ? new HashSet<>()
                : new HashSet<>(Arrays.asList(value.split(",")));
        allFields = checked.isEmpty() || checked.contains(ALL_FIELDS);
        account = checked.isEmpty() || checked.contains(ACCOUNT_FIELD);
        amount = checked.isEmpty() || checked.contains(AMOUNT_FIELD);
        category = checked.isEmpty() || checked.contains(CATEGORY_FIELD);
        project = checked.isEmpty() || checked.contains(PROJECT_FIELD);
        contact = checked.isEmpty() || checked.contains(CONTACT_FIELD);
        memo = checked.isEmpty() || checked.contains(MEMO_FIELD);
        splits = checked.isEmpty() || checked.contains(SPLITS_FIELD);
    }
}
