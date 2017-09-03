package ru.alexeystarchikov.moneywallet.Models;

import android.arch.persistence.room.ColumnInfo;
import android.arch.persistence.room.Entity;
import android.arch.persistence.room.Insert;
import android.arch.persistence.room.PrimaryKey;
import android.support.annotation.Nullable;

import java.math.BigDecimal;
import java.util.Date;

/**
 * Created by alexe on 03.09.2017.
 */

@Entity
public class HistoryScheduledTransaction {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "HistoryScheduleID")
    private int mId;
    @ColumnInfo(name = "EditMode")
    private ScheduleEditHistory mEditMode;
    @ColumnInfo(name = "ProcessingDate")
    private Date mProcessingDate;
    @ColumnInfo(name = "ParentScheduledTransactionID")
    private int mParentId;
    @ColumnInfo(name = "ReceiverReceiverID")
    @Nullable
    private Integer mReceiverId;
    @ColumnInfo(name = "Date")
    private Date mDate;
    @ColumnInfo(name = "AccountAccountID")
    private int mAccountId;
    @ColumnInfo(name = "Amount")
    private BigDecimal mAmount;
    @ColumnInfo(name = "CategoryCategoryID")
    @Nullable
    private Integer mCategoryId;
    @ColumnInfo(name = "ProjectProjectID")
    @Nullable
    private Integer mProjectId;
    @ColumnInfo(name = "IsConfirmed")
    private boolean mConfirmed;
    @ColumnInfo(name = "Number")
    @Nullable
    private String mNumber;
    @ColumnInfo(name = "Memo")
    @Nullable
    private String mMemo;
    @ColumnInfo(name = "Contact")
    @Nullable
    private String mContact;
    @ColumnInfo(name = "OtherTransactionHistoryScheduleID")
    @Nullable
    private Integer mOtherId;
    @ColumnInfo(name = "Type")
    private ScheduleType mType;
    @ColumnInfo(name = "RepeatPeriod")
    @Nullable
    private Integer mRepeatPeriod;
    @ColumnInfo(name = "RepeatCount")
    @Nullable
    private Integer mRepeatCount;
    @ColumnInfo(name = "NextPayDate")
    private Date mNextPayDate;
    @ColumnInfo(name = "PayedCount")
    private int mPayedCount;
    @ColumnInfo(name = "WorkingDaysOnly")
    private boolean mWorkingDaysOnly;
    @ColumnInfo(name = "ExecuteAutomatically")
    private boolean mExecuteAutomatically;
    @ColumnInfo(name = "GenerateNumber")
    private boolean mGenerateNumber;

}
