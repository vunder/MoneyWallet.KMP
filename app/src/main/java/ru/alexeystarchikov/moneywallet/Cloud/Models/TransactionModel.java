package ru.alexeystarchikov.moneywallet.Cloud.Models;

import android.app.Activity;
import android.content.Context;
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
import ru.alexeystarchikov.moneywallet.Models.Project;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.Models.Split;
import ru.alexeystarchikov.moneywallet.Models.Transaction;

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

    public static TransactionModel toTransactionModel(int transactionId, Context context) {
        Transaction transaction = MoneyWalletDatabase.getInstance(context.getApplicationContext())
                .getTransactionDao()
                .get(transactionId);
        TransactionModel model = processTransactionModel(transaction, context);

        if (transaction.getOtherTransactionId() != null) {
            model.OtherTransaction = processTransactionModel(
                    MoneyWalletDatabase.getInstance(context.getApplicationContext())
                            .getTransactionDao()
                            .get(transaction.getOtherTransactionId()),
                    context);
        }

        return model;
    }

    private static TransactionModel processTransactionModel(Transaction transaction, Context context) {
        MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(context.getApplicationContext());
        TransactionModel model = new TransactionModel();
        model.ID = Integer.toString(transaction.getId());
        model.Account = db.getAccountDao().get(transaction.getAccountId()).getName();
        model.Date = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(transaction.getDate());
        if (transaction.getReceiverId() != null) {
            model.Receiver = db.getReceiverDao().get(transaction.getReceiverId()).getName();
        }
        model.Amount = transaction.getAmount().toString();
        if (transaction.getCategoryId() != null) {
            model.Category = db.getCategoryDao().get(transaction.getCategoryId()).getFullName();
        }
        if (transaction.getProjectId() != null) {
            model.Project = db.getProjectDao().get(transaction.getProjectId()).getFullName();
        }
        if (transaction.getMemo() != null && transaction.getMemo().trim().length() > 0) {
            model.Memo = transaction.getMemo();
        }
        if (transaction.getNumber() != null && transaction.getNumber().trim().length() > 0) {
            model.Number = transaction.getNumber();
        }
        model.IsConfirmed = transaction.isConfirmed();
        if (transaction.getContact() != null && transaction.getContact().trim().length() > 0) {
            model.Contact = transaction.getContact();
        }

        for (Split split : db.getTransactionDao().getSplits(transaction.getId())) {
            if (model.Splits == null) {
                model.Splits = new ArrayList<>();
            }
            model.Splits.add(SplitModel.toSplitModel(split, context));
        }

        model.Position = LocationModel.toLocationModel(transaction.getId(), context);

        return model;
    }

    public static Transaction toTransaction(TransactionModel model, Activity activity) {
        MoneyWalletDatabase db = MoneyWalletDatabase.getInstance(activity.getApplicationContext());
        ru.alexeystarchikov.moneywallet.Models.Account account = db.getAccountDao().find(model.Account);
        if (account == null)
            return null;
        Transaction transaction = new Transaction();
        transaction.setAccountId(account.getId());
        transaction.setDate(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse(model.Date, new ParsePosition(0)));
        if (!TextUtils.isEmpty(model.Receiver)) {
            ru.alexeystarchikov.moneywallet.Models.Receiver receiver = db.getReceiverDao().find(model.Receiver);
            if (receiver == null) {
                receiver = new Receiver();
                receiver.setName(model.Receiver);
                receiver.setId((int)db.getReceiverDao().add(receiver));
            }
            transaction.setReceiverId(receiver.getId());
        }
        transaction.setAmount(BigDecimal.valueOf(Double.parseDouble(model.Amount)));
        if (!TextUtils.isEmpty(model.Category)) {
            String[] parts = model.Category.split(":");
            Integer parentId = null;
            ru.alexeystarchikov.moneywallet.Models.Category category = null;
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
        if (!TextUtils.isEmpty(model.Project)) {
            String[] parts = model.Project.split(":");
            Integer parentId = null;
            ru.alexeystarchikov.moneywallet.Models.Project project = null;
            for (int i = 0; i < parts.length; ++i) {
                project = parentId != null ? db.getProjectDao().find(parts[i], parentId) : db.getProjectDao().find(parts[i]);
                if (project == null) {
                    project = new Project(parts[i], null);
                    project.setParentId(parentId);
                    StringBuilder name = new StringBuilder(parts[0]);
                    for (int j = 1; j < i; ++j) {
                        name.append(":").append(parts[j]);
                    }
                    if (i > 0) {
                        name.append(":").append(parts[i]);
                    }
                    project.setFullName(name.toString());
                    parentId = (int)db.getProjectDao().add(project);
                }
                else
                {
                    parentId = project.getId();
                }
            }
            transaction.setProjectId(parentId);
        }
        if (!TextUtils.isEmpty(model.Memo)) {
            transaction.setMemo(model.Memo);
        }
        if (!TextUtils.isEmpty(model.Number)) {
            transaction.setNumber(model.Number);
        }
        transaction.setConfirmed(model.IsConfirmed);
        if (!TextUtils.isEmpty(model.Contact)) {
            transaction.setContact(model.Contact);
        }
        return transaction;
    }

    public TransactionModel() {

    }

    protected TransactionModel(Parcel in) {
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
