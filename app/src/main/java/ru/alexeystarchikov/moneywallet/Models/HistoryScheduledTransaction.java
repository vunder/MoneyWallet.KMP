package ru.alexeystarchikov.moneywallet.Models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Insert;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.util.Date;

@Entity(tableName = "HistoryScheduledTransaction")
@TypeConverters({ DateTypeConverter.class, ScheduleEditHistoryTypeConverter.class, ScheduleTypeTypeConverter.class,
        BigDecimalTypeConverter.class})
public class HistoryScheduledTransaction {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "HistoryScheduleID")
    private int mId;

    @ColumnInfo(name = "EditMode")
    @NonNull
    private ScheduleEditHistory mEditMode;

    @ColumnInfo(name = "ProcessingDate")
    @Nullable
    private Date mProcessingDate;

    @ColumnInfo(name = "ParentScheduledTransactionID")
    private int mParentId;

    @ColumnInfo(name = "ReceiverReceiverID")
    @Nullable
    private Integer mReceiverId;

    @ColumnInfo(name = "Date")
    @NonNull
    private Date mDate;

    @ColumnInfo(name = "AccountAccountID")
    private int mAccountId;

    @ColumnInfo(name = "Amount")
    @NonNull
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
    @NonNull
    private ScheduleType mType;

    @ColumnInfo(name = "RepeatPeriod")
    @Nullable

    private Integer mRepeatPeriod;
    @ColumnInfo(name = "RepeatCount")
    @Nullable
    private Integer mRepeatCount;

    @ColumnInfo(name = "NextPayDate")
    @NonNull
    private Date mNextPayDate;

    @ColumnInfo(name = "PayedCount")
    private int mPayedCount;
    @ColumnInfo(name = "WorkingDaysOnly")
    private boolean mWorkingDaysOnly;
    @ColumnInfo(name = "ExecuteAutomatically")
    private boolean mExecuteAutomatically;
    @ColumnInfo(name = "GenerateNumber", defaultValue = "0")
    private boolean mGenerateNumber;

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

    @NonNull
    public ScheduleEditHistory getEditMode() {
        return mEditMode;
    }

    public void setEditMode(@NonNull ScheduleEditHistory editMode) {
        mEditMode = editMode;
    }

    @Nullable
    public Date getProcessingDate() {
        return mProcessingDate;
    }

    public void setProcessingDate(@Nullable Date processingDate) {
        mProcessingDate = processingDate;
    }

    public int getParentId() {
        return mParentId;
    }

    public void setParentId(int parentId) {
        mParentId = parentId;
    }

    @Nullable
    public Integer getReceiverId() {
        return mReceiverId;
    }

    public void setReceiverId(@Nullable Integer receiverId) {
        mReceiverId = receiverId;
    }

    @NonNull
    public Date getDate() {
        return mDate;
    }

    public void setDate(@NonNull Date date) {
        mDate = date;
    }

    public int getAccountId() {
        return mAccountId;
    }

    public void setAccountId(int accountId) {
        mAccountId = accountId;
    }

    @NonNull
    public BigDecimal getAmount() {
        return mAmount;
    }

    public void setAmount(@NonNull BigDecimal amount) {
        mAmount = amount;
    }

    @Nullable
    public Integer getCategoryId() {
        return mCategoryId;
    }

    public void setCategoryId(@Nullable Integer categoryId) {
        mCategoryId = categoryId;
    }

    @Nullable
    public Integer getProjectId() {
        return mProjectId;
    }

    public void setProjectId(@Nullable Integer projectId) {
        mProjectId = projectId;
    }

    public boolean isConfirmed() {
        return mConfirmed;
    }

    public void setConfirmed(boolean confirmed) {
        mConfirmed = confirmed;
    }

    @Nullable
    public String getNumber() {
        return mNumber;
    }

    public void setNumber(@Nullable String number) {
        mNumber = number;
    }

    @Nullable
    public String getMemo() {
        return mMemo;
    }

    public void setMemo(@Nullable String memo) {
        mMemo = memo;
    }

    @Nullable
    public String getContact() {
        return mContact;
    }

    public void setContact(@Nullable String contact) {
        mContact = contact;
    }

    @Nullable
    public Integer getOtherId() {
        return mOtherId;
    }

    public void setOtherId(@Nullable Integer otherId) {
        mOtherId = otherId;
    }

    @NonNull
    public ScheduleType getType() {
        return mType;
    }

    public void setType(@NonNull ScheduleType type) {
        mType = type;
    }

    @Nullable
    public Integer getRepeatPeriod() {
        return mRepeatPeriod;
    }

    public void setRepeatPeriod(@Nullable Integer repeatPeriod) {
        mRepeatPeriod = repeatPeriod;
    }

    @Nullable
    public Integer getRepeatCount() {
        return mRepeatCount;
    }

    public void setRepeatCount(@Nullable Integer repeatCount) {
        mRepeatCount = repeatCount;
    }

    @NonNull
    public Date getNextPayDate() {
        return mNextPayDate;
    }

    public void setNextPayDate(@NonNull Date nextPayDate) {
        mNextPayDate = nextPayDate;
    }

    public int getPayedCount() {
        return mPayedCount;
    }

    public void setPayedCount(int payedCount) {
        mPayedCount = payedCount;
    }

    public boolean isWorkingDaysOnly() {
        return mWorkingDaysOnly;
    }

    public void setWorkingDaysOnly(boolean workingDaysOnly) {
        mWorkingDaysOnly = workingDaysOnly;
    }

    public boolean isExecuteAutomatically() {
        return mExecuteAutomatically;
    }

    public void setExecuteAutomatically(boolean executeAutomatically) {
        mExecuteAutomatically = executeAutomatically;
    }

    public boolean isGenerateNumber() {
        return mGenerateNumber;
    }

    public void setGenerateNumber(boolean generateNumber) {
        mGenerateNumber = generateNumber;
    }

}
