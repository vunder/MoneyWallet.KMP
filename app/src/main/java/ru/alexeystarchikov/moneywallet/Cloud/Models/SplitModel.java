package ru.alexeystarchikov.moneywallet.Cloud.Models;

import android.app.Activity;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Split;

public class SplitModel {
    public String ID;
    public String Category;
    public String Project;
    public String Memo;

    public static SplitModel toSplitModel(int splitId, Activity activity) {
        MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(activity.getApplicationContext());
        return toSplitModel(db.getTransactionDao().getSplit(splitId), activity);
    }

    public static SplitModel toSplitModel(Split split, Activity activity) {
        if (split == null)
            return null;
        MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(activity.getApplicationContext());
        SplitModel model = new SplitModel();
        model.ID = Integer.toString(split.getId());
        if (split.getCategoryId() != null) {
            model.Category = db.getCategoryDao().get(split.getCategoryId()).getFullName();
        }
        if (split.getProjectId() != null) {
            model.Project = db.getProjectDao().get(split.getProjectId()).getFullName();
        }
        if (split.getMemo() != null && split.getMemo().trim().length() > 0) {
            model.Memo = split.getMemo();
        }
        return model;
    }
}
