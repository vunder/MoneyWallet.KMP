package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;

import java.text.DateFormat;
import java.text.DateFormatSymbols;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.apptik.widget.multiselectspinner.MultiSelectSpinner;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Models.ScheduleType;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.Services.ScheduledTransactionFactory;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class TransactionRecurringFragment extends TransactionFragmentBase {

    public static TransactionRecurringFragment newInstance(int transactionId) {
        TransactionRecurringFragment fragment = new TransactionRecurringFragment();
        Bundle args = new Bundle();
        args.putInt(TransactionFragment.ARG_TRANSACTION_ID, transactionId);
        fragment.setArguments(args);
        return fragment;
    }

    private static final String FIELD_TEMPLATE = "TEMPLATE";
    private static final String FIELD_NEXT_PAY_DATE = "NEXT_PAY_DATE";
    private static final String FIELD_REPEAT_PERIOD = "REPEAT_PERIOD";
    private static final String FIELD_REPEAT_COUNT = "REPEAT_COUNT";
    private static final String FIELD_BUSINESS_DAYS_ONLY = "BUSINESS_DAYS_ONLY";
    private static final String FIELD_EXECUTE_AUTOMATICALLY = "EXECUTE_AUTOMATICALLY";
    private static final String FIELD_GENERATE_NUMBER = "GENERATE_NUMBER";

    public interface TransactionListener {
        void onChanged();
    }

    void setTransactionListener(TransactionListener listener) {
        mTransactionListener = listener;
    }

    private void raiseChanged() {
        if (mTransactionListener != null) {
            mTransactionListener.onChanged();
        }
    }

    @Inject
    ViewModelProvider.Factory mViewModelFactory;

    private TransactionEditViewModel mViewModel;
    private TransactionListener mTransactionListener;
    private int mScheduledTransactionId;
    private ScheduledTransaction mScheduledTransaction;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();
    private Unbinder mUnbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(TransactionEditViewModel.class);
        }

        if (getArguments() != null) {
            mScheduledTransactionId = getArguments().getInt(TransactionFragment.ARG_TRANSACTION_ID);
        }
        if (mScheduledTransactionId > 0) {
            if (getContext() != null) {
                mScheduledTransaction = mDatabase.getScheduledTransactionDao().get(mScheduledTransactionId);
            }
            if (getArguments().getBoolean(TransactionFragment.ARG_DUPLICATE, false)) {
                mScheduledTransaction.setId(0);
                mScheduledTransaction.setDate(Calendar.getInstance().getTime());
                mScheduledTransaction.setPayedCount(0);
                mScheduledTransactionId = 0;
                updateNextPayDate();
            }
        } else {
            mScheduledTransaction = new ScheduledTransaction();
        }
        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(FIELD_TEMPLATE)) {
                mScheduledTransaction.setType(ScheduleType.fromInt(savedInstanceState.getInt(FIELD_TEMPLATE)));
            }
            if (savedInstanceState.containsKey(FIELD_NEXT_PAY_DATE)) {
                mScheduledTransaction.setNextPayDate((Date) savedInstanceState.getSerializable(FIELD_NEXT_PAY_DATE));
            }
            if (savedInstanceState.containsKey(FIELD_REPEAT_PERIOD)) {
                mScheduledTransaction.setRepeatPeriod(savedInstanceState.getInt(FIELD_REPEAT_PERIOD));
            } else {
                mScheduledTransaction.setRepeatPeriod(null);
            }
            if (savedInstanceState.containsKey(FIELD_REPEAT_COUNT)) {
                mScheduledTransaction.setRepeatCount(savedInstanceState.getInt(FIELD_REPEAT_COUNT));
            } else {
                mScheduledTransaction.setRepeatCount(null);
            }
            if (savedInstanceState.containsKey(FIELD_BUSINESS_DAYS_ONLY)) {
                mScheduledTransaction.setBusinessDaysOnly(savedInstanceState.getBoolean(FIELD_BUSINESS_DAYS_ONLY));
            }
            if (savedInstanceState.containsKey(FIELD_EXECUTE_AUTOMATICALLY)) {
                mScheduledTransaction.setExecuteAutomatically(savedInstanceState.getBoolean(FIELD_EXECUTE_AUTOMATICALLY));
            }
            if (savedInstanceState.containsKey(FIELD_GENERATE_NUMBER)) {
                mScheduledTransaction.setGenerateNumber(savedInstanceState.getBoolean(FIELD_GENERATE_NUMBER));
            }
        }
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mViewModel.date().observe(getViewLifecycleOwner(), this::updateDate);
    }

    @Override
    public void onDestroy() {
        compositeDisposable.dispose();

        super.onDestroy();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putInt(FIELD_TEMPLATE, mScheduledTransaction.getType().getInt());
        outState.putSerializable(FIELD_NEXT_PAY_DATE, mScheduledTransaction.getNextPayDate());
        if (mScheduledTransaction.getRepeatPeriod() != null) {
            outState.putInt(FIELD_REPEAT_PERIOD, mScheduledTransaction.getRepeatPeriod());
        }
        if (mScheduledTransaction.getRepeatCount() != null) {
            outState.putInt(FIELD_REPEAT_COUNT, mScheduledTransaction.getRepeatCount());
        }
        outState.putBoolean(FIELD_BUSINESS_DAYS_ONLY, mScheduledTransaction.isBusinessDaysOnly());
        outState.putBoolean(FIELD_EXECUTE_AUTOMATICALLY, mScheduledTransaction.isExecuteAutomatically());
        outState.putBoolean(FIELD_GENERATE_NUMBER, mScheduledTransaction.isGenerateNumber());
    }

    @BindView(R.id.recurring_edit_date)
    TextView mEditDateTextView;
    @BindView(R.id.recurring_edit_single_day_of_week)
    Spinner mDayOfWeekSpinner;
    @BindView(R.id.recurring_edit_business_days_only)
    Switch mBusinessDaysSwitch;
    @BindView(R.id.recurring_edit_execute_automatically)
    Switch mExecuteAutomaticallySwitch;
    @BindView(R.id.recurring_edit_generate_number)
    Switch mGenerateNumberSwitch;
    @BindView(R.id.recurring_edit_repeat_count)
    TextInputEditText mCountEditText;
    @BindView(R.id.recurring_edit_period)
    TextInputEditText mPeriodEditText;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_transaction_recurring, container, false);

        mUnbinder = ButterKnife.bind(this, view);

        //Template
        if (getContext() != null) {
            ArrayAdapter<String> templateAdapter = new ArrayAdapter<>(
                    getContext(),
                    android.R.layout.simple_dropdown_item_1line,
                    new String[]{
                            getString(R.string.recurring_template_once),
                            getString(R.string.recurring_template_every_day),
                            getString(R.string.recurring_template_every_n_days),
                            getString(R.string.recurring_template_every_day_of_week),
                            getString(R.string.recurring_template_every_n_weeks),
                            getString(R.string.recurring_template_every_day_of_month),
                            getString(R.string.recurring_template_every_last_day_of_month),
                            getString(R.string.recurring_template_every_n_moths),
                            getString(R.string.recurring_template_every_day_of_year),
                            getString(R.string.recurring_template_every_days_of_week),
                            getString(R.string.recurring_template_every_some_day_of_week_of_month),
                            getString(R.string.recurring_template_every_first_business_day_of_month),
                            getString(R.string.recurring_template_every_last_business_day_of_month)
                    }
            );
            Spinner templateSpinner = view.findViewById(R.id.recurring_edit_template);
            templateSpinner.setAdapter(templateAdapter);
            //Shifting back for 1 to match ScheduleType to position
            //ScheduleType starts from None value, but the list shows items from Once, which has value 1
            templateSpinner.setSelection(mScheduledTransaction.getType().getInt() - 1);
            templateSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long id) {
                    //Shifting forward for 1 to match ScheduleType to position
                    //ScheduleType starts from None value, but the list shows items from Once, which has value 1
                    ScheduleType scheduleType = ScheduleType.fromInt(pos + 1);
                    if (scheduleType != mScheduledTransaction.getType()) {
                        mScheduledTransaction.setType(scheduleType);
                        mScheduledTransaction.setRepeatPeriod(null);
                        mScheduledTransaction.setRepeatCount(null);
                        updateNextPayDate();
                        View fragmentView = getView();
                        if (fragmentView != null) {
                            updateRepeatValues(fragmentView);
                            updateViewVisibility(fragmentView);
                        }
                        raiseChanged();
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> adapterView) {

                }
            });
            //Date
            updateStartDate();
            //Days of week
            Calendar calendar = Calendar.getInstance(Locale.getDefault());
            int firstDayOfWeek = calendar.getFirstDayOfWeek();
            ArrayAdapter<String> daysOfWeekAdapter = new ArrayAdapter<>(
                    getContext(),
                    android.R.layout.simple_list_item_multiple_choice
            );
            String[] weekDays = new DateFormatSymbols(Locale.getDefault()).getWeekdays();
            for (int i = firstDayOfWeek; i < 8; ++i) {
                daysOfWeekAdapter.add(weekDays[i]);
            }
            for (int i = 1; i < firstDayOfWeek; ++i) {
                daysOfWeekAdapter.add(weekDays[i]);
            }
            MultiSelectSpinner daysOfWeekSpinner = view.findViewById(R.id.recurring_edit_days_of_week);
            daysOfWeekSpinner
                    .setListAdapter(daysOfWeekAdapter)
                    .setListener(selected -> {
                        if (selected != null) {
                            int period = 0;
                            for (int i = 0; i < selected.length; ++i) {
                                if (selected[i]) {
                                    period = period | (1 << i);
                                }
                            }
                            if (mScheduledTransaction.getRepeatPeriod() != null && !mScheduledTransaction.getRepeatPeriod().equals(period)) {
                                mScheduledTransaction.setRepeatPeriod(period);
                                updateNextPayDate();
                                raiseChanged();
                            }
                        }
                    });
            updateRepeatValues(view);
            //Day of week in month
            ArrayAdapter<String> singleDayOfWeekAdapter = new ArrayAdapter<>(
                    getContext(),
                    android.R.layout.simple_list_item_activated_1
            );
            for (int i = firstDayOfWeek; i < 8; ++i) {
                singleDayOfWeekAdapter.add(weekDays[i]);
            }
            for (int i = 1; i < firstDayOfWeek; ++i) {
                singleDayOfWeekAdapter.add(weekDays[i]);
            }
            mDayOfWeekSpinner.setAdapter(singleDayOfWeekAdapter);
            Spinner weekOfMonthSpinner = view.findViewById(R.id.recurring_edit_week_of_month);
            if (mScheduledTransaction.getRepeatPeriod() != null) {
                int dayOfWeek = (mScheduledTransaction.getRepeatPeriod() & 0xFF) % 7;
                int weekPosition = (mScheduledTransaction.getRepeatPeriod() >> 8) & 0xFF;
                mDayOfWeekSpinner.setSelection(dayOfWeek);
                weekOfMonthSpinner.setSelection(weekPosition);
            }
            AdapterView.OnItemSelectedListener dayOfWeekOfMonthListener = new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> adapterView, View view, int i, long l) {
                    int dayOfWeek = mDayOfWeekSpinner.getSelectedItemPosition();
                    int weekPosition = weekOfMonthSpinner.getSelectedItemPosition();
                    int repeatPeriod = (dayOfWeek % 7) & 0xFF + ((weekPosition & 0xFF) >> 8);
                    if (mScheduledTransaction.getRepeatPeriod() == null ||
                            !mScheduledTransaction.getRepeatPeriod().equals(repeatPeriod)) {
                        mScheduledTransaction.setRepeatPeriod(repeatPeriod);
                        updateNextPayDate();
                    }
                    raiseChanged();
                }

                @Override
                public void onNothingSelected(AdapterView<?> adapterView) {

                }
            };
            mDayOfWeekSpinner.setOnItemSelectedListener(dayOfWeekOfMonthListener);
            weekOfMonthSpinner.setOnItemSelectedListener(dayOfWeekOfMonthListener);

            //Business days
            mBusinessDaysSwitch.setChecked(mScheduledTransaction.isBusinessDaysOnly());
            mBusinessDaysSwitch.setOnCheckedChangeListener((compoundButton, b) -> {
                if (mScheduledTransaction.isBusinessDaysOnly() != b) {
                    mScheduledTransaction.setBusinessDaysOnly(b);
                    updateNextPayDate();
                }
                raiseChanged();
            });
            //Execute automatically
            mExecuteAutomaticallySwitch.setChecked(mScheduledTransaction.isExecuteAutomatically());
            mExecuteAutomaticallySwitch.setOnCheckedChangeListener((compoundButton, b) -> {
                mScheduledTransaction.setExecuteAutomatically(b);
                raiseChanged();
            });
            //Generate number
            mGenerateNumberSwitch.setChecked(mScheduledTransaction.isGenerateNumber());
            mGenerateNumberSwitch.setOnCheckedChangeListener((compoundButton, b) -> {
                mScheduledTransaction.setGenerateNumber(b);
                raiseChanged();
            });
        }
        //Repeat count
        compositeDisposable.add(RxTextView.textChanges(mCountEditText)
                .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribe(o -> {
                    int count = 0;
                    if (o.length() > 0)
                        count = Math.abs(Integer.parseInt(o));
                    if (count > 0) {
                        if (mScheduledTransaction.getRepeatCount() == null || count != mScheduledTransaction.getRepeatCount())
                            mScheduledTransaction.setRepeatCount(count);
                    } else {
                        mScheduledTransaction.setRepeatCount(null);
                    }
                    raiseChanged();
                }));

        //Repeat period
        compositeDisposable.add(RxTextView.textChanges(mPeriodEditText)
                .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribe(o -> {
                    int period = 0;
                    if (o.length() > 0) {
                        try {
                            period = Math.abs(Integer.parseInt(o));
                        } catch (NumberFormatException ignored) {
                        }
                    }
                    if (period > 0) {
                        if (mScheduledTransaction.getRepeatPeriod() == null || period != mScheduledTransaction.getRepeatPeriod())
                            mScheduledTransaction.setRepeatPeriod(period);
                    } else {
                        mScheduledTransaction.setRepeatPeriod(null);
                    }
                    raiseChanged();
                }));

        updateViewVisibility(view);

        return view;
    }

    @Override
    public void onDestroyView() {
        if (mUnbinder != null) {
            mUnbinder.unbind();
        }

        super.onDestroyView();
    }

    private void updateRepeatValues(View view) {
        //Repeat period
        TextInputEditText periodEditText = view.findViewById(R.id.recurring_edit_period);
        periodEditText.setText(
                mScheduledTransaction.getRepeatPeriod() != null ?
                        Integer.toString(mScheduledTransaction.getRepeatPeriod()) :
                        ""
        );
        //Day of week
        MultiSelectSpinner daysOfWeekSpinner = view.findViewById(R.id.recurring_edit_days_of_week);
        if (mScheduledTransaction.getRepeatPeriod() != null) {
            for (int i = 0; i < 7; ++i) {
                int shift = 1 << i;
                if ((mScheduledTransaction.getRepeatPeriod() & shift) != 0) {
                    daysOfWeekSpinner.selectItem(i, true);
                }
            }
        }

        //Repeat count
        mCountEditText.setText(
                mScheduledTransaction.getRepeatCount() != null ?
                        Integer.toString(mScheduledTransaction.getRepeatCount()) :
                        ""
        );
    }

    private void updateViewVisibility(View view) {
        boolean isPeriodical = mScheduledTransaction.getType() == ScheduleType.EveryNDays ||
                mScheduledTransaction.getType() == ScheduleType.EveryNWeeks ||
                mScheduledTransaction.getType() == ScheduleType.EveryNMonths;
        boolean isRepeatable = mScheduledTransaction.getType() != ScheduleType.Once;

        ScheduleType scheduleType = mScheduledTransaction.getType();

        view.findViewById(R.id.recurring_edit_period_layout).setVisibility(isPeriodical ? View.VISIBLE : View.GONE);
        view.findViewById(R.id.recurring_edit_days_of_week_title).setVisibility(
                scheduleType == ScheduleType.EveryDaysOfWeek ? View.VISIBLE : View.GONE
        );
        view.findViewById(R.id.recurring_edit_days_of_week).setVisibility(
                scheduleType == ScheduleType.EveryDaysOfWeek ? View.VISIBLE : View.GONE
        );

        //EverySomeDayOfWeekOfMonth
        int everySomeDayOfWeekOfMonth = scheduleType == ScheduleType.EverySomeDayOfWeekOfMonth ?
                View.VISIBLE :
                View.GONE;
        view.findViewById(R.id.recurring_edit_single_day_of_week_title).setVisibility(everySomeDayOfWeekOfMonth);
        mDayOfWeekSpinner.setVisibility(everySomeDayOfWeekOfMonth);
        view.findViewById(R.id.recurring_edit_week_of_month_title).setVisibility(everySomeDayOfWeekOfMonth);
        view.findViewById(R.id.recurring_edit_week_of_month).setVisibility(everySomeDayOfWeekOfMonth);

        //isRepeatable
        view.findViewById(R.id.recurring_edit_repeat_count_layout).setVisibility(isRepeatable ? View.VISIBLE : View.GONE);
        mBusinessDaysSwitch.setVisibility(
                (scheduleType == ScheduleType.EveryFirstBankingDayOfMonth ||
                        scheduleType == ScheduleType.EveryLastBankingDayOfMonth ||
                        scheduleType == ScheduleType.Once) ?
                        View.GONE :
                        View.VISIBLE
        );
    }

    private void updateNextPayDate() {
        mScheduledTransaction.setNextPayDate(ScheduledTransactionFactory.getNextPayDate(
                mScheduledTransaction.getType(),
                mScheduledTransaction.getDate(),
                mScheduledTransaction.getDate(),
                mScheduledTransaction.getPayedCount(),
                mScheduledTransaction.getRepeatPeriod(),
                mScheduledTransaction.isBusinessDaysOnly()
        ));
    }

    private void updateStartDate() {
        mEditDateTextView.setText(DateFormat.getDateInstance().format(mScheduledTransaction.getDate()));
    }

    private void updateDate(Date date) {
        if (mScheduledTransaction.getDate().compareTo(date) != 0) {
            mScheduledTransaction.setDate(date);
            updateStartDate();
            updateNextPayDate();
        }
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public int saveTransaction(int transactionId) {
        if (getContext() != null) {
            ScheduledTransaction scheduledTransaction = mDatabase.getScheduledTransactionDao().get(transactionId);
            scheduledTransaction.setType(mScheduledTransaction.getType());
            scheduledTransaction.setRepeatPeriod(mScheduledTransaction.getRepeatPeriod());
            scheduledTransaction.setRepeatCount(mScheduledTransaction.getRepeatCount());
            scheduledTransaction.setNextPayDate(mScheduledTransaction.getNextPayDate());
            scheduledTransaction.setPayedCount(mScheduledTransaction.getPayedCount());
            scheduledTransaction.setBusinessDaysOnly(mScheduledTransaction.isBusinessDaysOnly());
            scheduledTransaction.setExecuteAutomatically(mScheduledTransaction.isExecuteAutomatically());
            scheduledTransaction.setGenerateNumber(mScheduledTransaction.isGenerateNumber());
            mDatabase.getScheduledTransactionDao().update(scheduledTransaction);

            if (scheduledTransaction.getOtherTransactionId() != null) {
                ScheduledTransaction otherScheduledTransaction = mDatabase.getScheduledTransactionDao().get(scheduledTransaction.getOtherTransactionId());
                otherScheduledTransaction.setType(ScheduleType.None);
                otherScheduledTransaction.setRepeatPeriod(mScheduledTransaction.getRepeatPeriod());
                otherScheduledTransaction.setRepeatCount(mScheduledTransaction.getRepeatCount());
                otherScheduledTransaction.setNextPayDate(mScheduledTransaction.getNextPayDate());
                otherScheduledTransaction.setPayedCount(mScheduledTransaction.getPayedCount());
                otherScheduledTransaction.setBusinessDaysOnly(mScheduledTransaction.isBusinessDaysOnly());
                otherScheduledTransaction.setExecuteAutomatically(mScheduledTransaction.isExecuteAutomatically());
                otherScheduledTransaction.setGenerateNumber(mScheduledTransaction.isGenerateNumber());
                mDatabase.getScheduledTransactionDao().update(otherScheduledTransaction);
            }
        }

        return transactionId;
    }

}
