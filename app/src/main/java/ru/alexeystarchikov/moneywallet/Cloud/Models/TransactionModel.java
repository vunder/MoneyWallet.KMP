package ru.alexeystarchikov.moneywallet.Cloud.Models;

import android.os.Parcel;
import android.os.Parcelable;
import android.text.TextUtils;

import java.math.BigDecimal;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Category;
import ru.alexeystarchikov.moneywallet.Models.DateTypeConverter;
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.Transaction;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.SplitNotificationModel;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotification;
import ru.alexeystarchikov.moneywallet.Services.Notifications.Models.TransactionNotificationModel;
import ru.alexeystarchikov.moneywallet.Utils;

public class TransactionModel implements Parcelable {
    public String ID;
    public String Account;
    public String Date;
    public String Receiver;
    public String Amount;
    public String Category;
    public String Project;
    public String Memo;
    public String Number;
    public boolean IsConfirmed;
    public String Contact;
    public List<SplitModel> Splits;
    public LocationModel Position;
    public TransactionModel OtherTransaction;

    public static TransactionModel toTransactionModel(TransactionNotification transactionNotification) {
        TransactionModel model = processTransactionModel(transactionNotification.Transaction);

        if (transactionNotification.OtherTransaction != null) {
            model.OtherTransaction = processTransactionModel(transactionNotification.OtherTransaction);
        }

        return model;
    }

    private static TransactionModel processTransactionModel(TransactionNotificationModel transactionNotification) {
        TransactionModel model = new TransactionModel();
        model.ID = Integer.toString(transactionNotification.Id);
        model.Account = transactionNotification.Account.getName();
        model.Date = DateTypeConverter.toString(transactionNotification.Date);
        if (transactionNotification.Receiver != null) {
            model.Receiver = transactionNotification.Receiver.getName();
        }
        model.Amount = transactionNotification.Amount.toString();
        if (transactionNotification.Category != null) {
            model.Category = transactionNotification.Category.getFullName();
        }
        if (transactionNotification.Project != null) {
            model.Project = transactionNotification.Project.getFullName();
        }
        if (transactionNotification.Memo != null && !Utils.isEmpty(transactionNotification.Memo.trim())) {
            model.Memo = transactionNotification.Memo;
        }
        if (transactionNotification.Number != null && !Utils.isEmpty(transactionNotification.Number.trim())) {
            model.Number = transactionNotification.Number;
        }
        model.IsConfirmed = transactionNotification.Confirmed;
        if (transactionNotification.Contact != null && !Utils.isEmpty(transactionNotification.Contact.trim())) {
            model.Contact = transactionNotification.Contact;
        }

        if (transactionNotification.Splits != null) {
            for (SplitNotificationModel split : transactionNotification.Splits) {
                if (model.Splits == null) {
                    model.Splits = new ArrayList<>();
                }
                model.Splits.add(SplitModel.toSplitModel(split));
            }
        }

        model.Position = LocationModel.toLocationModel(transactionNotification.Location);

        return model;
    }

    public static Transaction toTransaction(TransactionModel model, MoneyWalletDatabase db) {
        ru.alexeystarchikov.moneywallet.Models.Account account = db.getAccountDao().find(model.Account);
        if (account == null)
            return null;
        Transaction transaction = new Transaction();
        transaction.setAccountId(account.getId());
        transaction.setDate(DateTypeConverter.toDate(model.Date));
        if (!Utils.isEmpty(model.Receiver)) {
            ru.alexeystarchikov.moneywallet.Models.Receiver receiver = db.getReceiverDao().find(model.Receiver);
            if (receiver == null) {
                receiver = new Receiver();
                receiver.setName(model.Receiver);
                receiver.setId((int)db.getReceiverDao().add(receiver));
            }
            transaction.setReceiverId(receiver.getId());
        }
        transaction.setAmount(BigDecimal.valueOf(Double.parseDouble(model.Amount)));
        if (!Utils.isEmpty(model.Category)) {
            String[] parts = model.Category.split(":");
            Integer parentId = null;
            ru.alexeystarchikov.moneywallet.Models.Category category;
            for (int i = 0; i < parts.length; ++i) {
                category = parentId != null ? db.getCategoryDao().find(parts[i], parentId) : db.getCategoryDao().find(parts[i]);
                if (category == null) {
                    category = new Category(parts[i], transaction.getAmount().compareTo(BigDecimal.ZERO) > 0);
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
            transaction.setCategoryId(parentId);
        }
        if (!Utils.isEmpty(model.Project)) {
            String[] parts = model.Project.split(":");
            Project project = db.getProjectDao().findFullname(model.Project);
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
            transaction.setProjectId(parentId);
        }
        if (!Utils.isEmpty(model.Memo)) {
            transaction.setMemo(model.Memo);
        }
        if (!Utils.isEmpty(model.Number)) {
            transaction.setNumber(model.Number);
        }
        transaction.setConfirmed(model.IsConfirmed);
        if (!Utils.isEmpty(model.Contact)) {
            transaction.setContact(model.Contact);
        }
        if (model.Splits != null && model.Splits.size() > 0) {
            transaction.setCategoryId(null);
            transaction.setProjectId(null);
        }
        return transaction;
    }

    public TransactionModel() {

    }

    private TransactionModel(Parcel in) {
        loadFromParcel(in);
        if (in.readByte() == 0) {
            OtherTransaction = null;
        } else {
            OtherTransaction = new TransactionModel();
            OtherTransaction.loadFromParcel(in);
        }
    }

    private void loadFromParcel(Parcel in) {
        ID = in.readString();
        Account = in.readString();
        Date = in.readString();
        if (in.readByte() == 0) {
            Receiver = null;
        } else {
            Receiver = in.readString();
        }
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
        if (in.readByte() == 0) {
            Number = null;
        } else {
            Number = in.readString();
        }
        IsConfirmed = in.readByte() == 1;
        if (in.readByte() == 0) {
            Contact = null;
        } else {
            Contact = in.readString();
        }
        if (in.readByte() == 0) {
            Position = null;
        } else {
            Position = in.readParcelable(LocationModel.class.getClassLoader());
        }
        if (in.readInt() == 0) {
            Splits = null;
        } else {
            int count = in.readInt();
            Splits = new ArrayList<>();
            for (int i = 0; i < count; ++i) {
                Splits.add(in.readParcelable(SplitModel.class.getClassLoader()));
            }
        }
    }

    public static final Parcelable.Creator<TransactionModel> CREATOR = new Parcelable.Creator<TransactionModel>() {
        @Override
        public TransactionModel createFromParcel(Parcel in) {
            return new TransactionModel(in);
        }

        @Override
        public TransactionModel[] newArray(int size) {
            return new TransactionModel[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel parcel, int flags) {
        saveToParcel(parcel, flags);
        if (OtherTransaction != null) {
            parcel.writeByte((byte) 1);
            OtherTransaction.saveToParcel(parcel, flags);
        } else {
            parcel.writeByte((byte) 0);
        }
    }

    private void saveToParcel(Parcel parcel, int flags) {
        parcel.writeString(ID);
        parcel.writeString(Account);
        parcel.writeString(Date);
        if (Receiver != null && Receiver.length() > 0) {
            parcel.writeByte((byte)1);
            parcel.writeString(Receiver);
        } else {
            parcel.writeByte((byte)0);
        }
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
        if (Number != null && Number.length() > 0) {
            parcel.writeByte((byte)1);
            parcel.writeString(Number);
        } else {
            parcel.writeByte((byte)0);
        }
        if (IsConfirmed) {
            parcel.writeByte((byte) 1);
        } else {
            parcel.writeByte((byte) 0);
        }
        if (Contact != null && Contact.length() > 0) {
            parcel.writeByte((byte)1);
            parcel.writeString(Contact);
        } else {
            parcel.writeByte((byte)0);
        }
        if (Position != null) {
            parcel.writeByte((byte) 1);
            parcel.writeParcelable(Position, flags);
        } else {
            parcel.writeByte((byte) 0);
        }
        if (Splits != null && Splits.size() > 0) {
            parcel.writeInt(Splits.size());
            for (int i = 0; i < Splits.size(); ++i) {
                parcel.writeParcelable(Splits.get(i), flags);
            }
        } else {
            parcel.writeInt(0);
        }
    }
}
