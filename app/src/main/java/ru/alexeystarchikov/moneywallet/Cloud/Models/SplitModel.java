package ru.alexeystarchikov.moneywallet.Cloud.Models;

import android.os.Parcel;
import android.os.Parcelable;

import java.math.BigDecimal;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.SplitNotificationModel;
import ru.alexeystarchikov.moneywallet.StringUtils;

public class SplitModel implements Parcelable {
    public String ID;
    public String Amount;
    public String Category;
    public String Project;
    public String Memo;

    static SplitModel toSplitModel(SplitNotificationModel split) {
        if (split == null)
            return null;
        SplitModel model = new SplitModel();
        model.ID = Integer.toString(split.Id);
        model.Amount = split.Amount.toString();
        if (split.Category != null) {
            model.Category = split.Category.getFullName();
        }
        if (split.Project != null) {
            model.Project = split.Project.getFullName();
        }
        if (split.Memo != null && !StringUtils.isEmpty(split.Memo.trim())) {
            model.Memo = split.Memo;
        }
        return model;
    }

    public static Split toSplit(SplitModel model, MoneyWalletDatabase db) {
        Split split = new Split();
        split.setId(Integer.parseInt(model.ID));
        split.setAmount(BigDecimal.valueOf(Double.parseDouble(model.Amount)));
        if (!StringUtils.isEmpty(model.Category)) {
            String[] parts = model.Category.split(":");
            Integer parentId = null;
            ru.alexeystarchikov.moneywallet.Models.Category category;
            for (int i = 0; i < parts.length; ++i) {
                category = parentId != null ? db.getCategoryDao().find(parts[i], parentId) : db.getCategoryDao().find(parts[i]);
                if (category == null) {
                    category = new Category(parts[i], split.getAmount().compareTo(BigDecimal.ZERO) > 0);
                    category.setParentId(parentId);
                    StringBuilder name = new StringBuilder(parts[0]);
                    for (int j = 1; j < i; ++j) {
                        name.append(":").append(parts[j]);
                    }
                    if (i > 0) {
                        name.append(":").append(parts[i]);
                    }
                    category.setFullName(name.toString());
                    parentId = (int)db.getCategoryDao().add(category);
                }
                else
                {
                    parentId = category.getId();
                }
            }
            split.setCategoryId(parentId);
        }
        if (!StringUtils.isEmpty(model.Project)) {
            String[] parts = model.Project.split(":");
            ru.alexeystarchikov.moneywallet.Models.Project project = db.getProjectDao().findFullname(model.Project);
            if (project == null) {
                project = new Project(parts[parts.length - 1], null);
                project.setFullName(model.Project);
                project.setId((int) db.getProjectDao().add(project));
            }
            Integer parentId = project.getId();
            //TODO: When projects would get parentness support use code below
//            Integer parentId = null;
//            ru.alexeystarchikov.moneywallet.Models.Project project;
//            for (int i = 0; i < parts.length; ++i) {
//                project = parentId != null ? db.getProjectDao().find(parts[i], parentId) : db.getProjectDao().find(parts[i]);
//                if (project == null) {
//                    project = new Project(parts[i], null);
//                    project.setParentId(parentId);
//                    StringBuilder name = new StringBuilder(parts[0]);
//                    for (int j = 1; j < i; ++j) {
//                        name.append(":").append(parts[j]);
//                    }
//                    if (i > 0) {
//                        name.append(":").append(parts[i]);
//                    }
//                    project.setFullName(name.toString());
//                    parentId = (int)db.getProjectDao().add(project);
//                }
//                else
//                {
//                    parentId = project.getId();
//                }
//            }
            split.setProjectId(parentId);
        }
        if (!StringUtils.isEmpty(model.Memo)) {
            split.setMemo(model.Memo);
        }
        return split;
    }

    public SplitModel() {

    }

    private SplitModel(Parcel in) {
        ID = in.readString();
        Amount = in.readString();
        if (in.readByte() == 0) {
            Category = null;
        } else {
            Category = in.readString();
        }
        if (in.readByte() == 0) {
            Project = null;
        } else {
            Project = in.readString();
        }
        if (in.readByte() == 0) {
            Memo = null;
        } else {
            Memo = in.readString();
        }
    }

    public static final Creator<SplitModel> CREATOR = new Creator<SplitModel>() {
        @Override
        public SplitModel createFromParcel(Parcel in) {
            return new SplitModel(in);
        }

        @Override
        public SplitModel[] newArray(int size) {
            return new SplitModel[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        parcel.writeString(ID);
        parcel.writeString(Amount);
        if (Category != null && Category.length() > 0) {
            parcel.writeByte((byte)1);
            parcel.writeString(Category);
        } else {
            parcel.writeByte((byte)0);
        }
        if (Project != null && Project.length() > 0) {
            parcel.writeByte((byte)1);
            parcel.writeString(Project);
        } else {
            parcel.writeByte((byte)0);
        }
        if (Memo != null && Memo.length() > 0) {
            parcel.writeByte((byte)1);
            parcel.writeString(Memo);
        } else {
            parcel.writeByte((byte)0);
        }
    }
}
