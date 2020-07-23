package ru.alexeystarchikov.moneywallet.models;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;
import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

@Entity(tableName = "ScheduledTransaction",
        indices = {
                @Index(name = "ScheduledTransactionReceiverIndex", value = "ReceiverReceiverID"),
                @Index(name = "ScheduledTransactionAccountIndex", value = "AccountAccountID"),
                @Index(name = "ScheduledTransactionCategoryIndex", value = "CategoryCategoryID"),
                @Index(name = "ScheduledTransactionProjectIndex", value = "ProjectProjectID"),
                @Index(name = "ScheduledTransactionOtherTransactionIndex", value = "OtherTransactionScheduleID")
        }
)
@TypeConverters({DateTypeConverter.class, ScheduleTypeTypeConverter.class, BigDecimalTypeConverter.class})
public class ScheduledTransaction {

    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "ScheduleID")
    private int mId;

    @ColumnInfo(name = "ReceiverReceiverID")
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

    @ColumnInfo(name = "OtherTransactionScheduleID")
    @Nullable
    private Integer mOtherTransactionId;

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
    private boolean mBusinessDaysOnly;

    @ColumnInfo(name = "ExecuteAutomatically", defaultValue = "0")
    private boolean mExecuteAutomatically;

    @ColumnInfo(name = "GenerateNumber", defaultValue = "0")
    private boolean mGenerateNumber;

    public ScheduledTransaction() {
        mType = ScheduleType.Once;
        mDate = Calendar.getInstance(Locale.getDefault()).getTime();
        mNextPayDate = mDate;
        mAmount = BigDecimal.ZERO;
    }

    public int getId() {
        return mId;
    }

    public void setId(int id) {
        mId = id;
    }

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
    public Integer getOtherTransactionId() {
        return mOtherTransactionId;
    }

    public void setOtherTransactionId(@Nullable Integer otherTransactionId) {
        mOtherTransactionId = otherTransactionId;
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

    public boolean isBusinessDaysOnly() {
        return mBusinessDaysOnly;
    }

    public void setBusinessDaysOnly(boolean businessDaysOnly) {
        mBusinessDaysOnly = businessDaysOnly;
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
