package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelProviders;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.DateFormat;
import java.text.DateFormatSymbols;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnCheckedChanged;
import butterknife.OnItemSelected;
import butterknife.Unbinder;
import io.apptik.widget.multiselectspinner.MultiSelectSpinner;
import io.reactivex.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Models.ScheduleType;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.ViewModels.TransactionEditViewModel;


public class TransactionRecurringFragment extends TransactionFragmentBase {

    public static TransactionRecurringFragment newInstance() {
        return new TransactionRecurringFragment();
    }

    @Inject
    ViewModelProvider.Factory mViewModelFactory;

    private TransactionEditViewModel mViewModel;
    private CompositeDisposable compositeDisposable = new CompositeDisposable();
    private Unbinder mUnbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
            mViewModel = ViewModelProviders.of(getActivity(), mViewModelFactory).get(TransactionEditViewModel.class);
        }
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mViewModel.date().observe(getViewLifecycleOwner(), x -> mEditDateTextView.setText(DateFormat.getDateInstance().format(x)));
        //Shifting back for 1 to match ScheduleType to position
        mViewModel.scheduleType().observe(getViewLifecycleOwner(), type -> mTemplateSpinner.setSelection(type.getInt() - 1));
        mViewModel.scheduleType().observe(getViewLifecycleOwner(), scheduleType -> {
            boolean isPeriodical = scheduleType == ScheduleType.EveryNDays ||
                    scheduleType == ScheduleType.EveryNWeeks ||
                    scheduleType == ScheduleType.EveryNMonths;
            boolean isRepeatable = scheduleType != ScheduleType.Once;

            mPeriodEditLayout.setVisibility(isPeriodical ? View.VISIBLE : View.GONE);
            mDaysOfWeekTitleTextView.setVisibility(
                    scheduleType == ScheduleType.EveryDaysOfWeek ? View.VISIBLE : View.GONE
            );
            mDaysOfWeekSpinner.setVisibility(
                    scheduleType == ScheduleType.EveryDaysOfWeek ? View.VISIBLE : View.GONE
            );

            //EverySomeDayOfWeekOfMonth
            int everySomeDayOfWeekOfMonth = scheduleType == ScheduleType.EverySomeDayOfWeekOfMonth ?
                    View.VISIBLE :
                    View.GONE;
            mDayOfWeekTitleTextView.setVisibility(everySomeDayOfWeekOfMonth);
            mDayOfWeekSpinner.setVisibility(everySomeDayOfWeekOfMonth);
            mWeekOfMonthTextView.setVisibility(everySomeDayOfWeekOfMonth);
            mWeekOfMonthSpinner.setVisibility(everySomeDayOfWeekOfMonth);

            //isRepeatable
            mCountEditLayout.setVisibility(isRepeatable ? View.VISIBLE : View.GONE);
            mBusinessDaysSwitch.setVisibility(
                    (scheduleType == ScheduleType.EveryFirstBankingDayOfMonth ||
                            scheduleType == ScheduleType.EveryLastBankingDayOfMonth ||
                            scheduleType == ScheduleType.Once) ?
                            View.GONE :
                            View.VISIBLE
            );
        });
        mViewModel.repeatCount().observe(getViewLifecycleOwner(), text -> {
            String oldText = mCountEditText.getText() != null ? mCountEditText.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                mCountEditText.setText(text);
            }
        });
        mViewModel.repeatPeriod().observe(getViewLifecycleOwner(), text -> {
            String oldText = mPeriodEditText.getText() != null ? mPeriodEditText.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                mPeriodEditText.setText(text);
                Integer period = mViewModel.getRepeatPeriod();
                if (period != null) {
                    for (int i = 0; i < 7; ++i) {
                        int shift = 1 << i;
                        if ((mViewModel.getRepeatPeriod() & shift) != 0) {
                            mDaysOfWeekSpinner.selectItem(i, true);
                        }
                    }
                    int dayOfWeek = (period & 0xFF) % 7;
                    int weekPosition = (period >> 8) & 0xFF;
                    mDayOfWeekSpinner.setSelection(dayOfWeek);
                    mWeekOfMonthSpinner.setSelection(weekPosition);
                }
            }
        });
        mViewModel.businessDaysOnly().observe(getViewLifecycleOwner(), mBusinessDaysSwitch::setChecked);
        mViewModel.executeAutomatically().observe(getViewLifecycleOwner(), mExecuteAutomaticallySwitch::setChecked);
        mViewModel.generateNumber().observe(getViewLifecycleOwner(), mGenerateNumberSwitch::setChecked);
    }

    @Override
    public void onDestroy() {
        compositeDisposable.dispose();

        super.onDestroy();
    }

    @BindView(R.id.recurring_edit_template)
    Spinner mTemplateSpinner;
    @BindView(R.id.recurring_edit_days_of_week_title)
    TextView mDaysOfWeekTitleTextView;
    @BindView(R.id.recurring_edit_days_of_week)
    MultiSelectSpinner mDaysOfWeekSpinner;
    @BindView(R.id.recurring_edit_week_of_month)
    Spinner mWeekOfMonthSpinner;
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
    @BindView(R.id.recurring_edit_period_layout)
    TextInputLayout mPeriodEditLayout;
    @BindView(R.id.recurring_edit_single_day_of_week_title)
    TextView mDayOfWeekTitleTextView;
    @BindView(R.id.recurring_edit_week_of_month_title)
    TextView mWeekOfMonthTextView;
    @BindView(R.id.recurring_edit_repeat_count_layout)
    TextInputLayout mCountEditLayout;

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
            mTemplateSpinner.setAdapter(templateAdapter);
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
            mDaysOfWeekSpinner
                    .setListAdapter(daysOfWeekAdapter)
                    .setListener(selected -> {
                        if (selected != null) {
                            int period = 0;
                            for (int i = 0; i < selected.length; ++i) {
                                if (selected[i]) {
                                    period = period | (1 << i);
                                }
                            }
                            mViewModel.setRepeatPeriod(period > 0 ? period : null);
                        }
                    });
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
        }
        //Repeat count
        compositeDisposable.add(RxTextView.textChanges(mCountEditText)
                .debounce(Settings.SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribe(o -> {
                    int count = 0;
                    if (o.length() > 0) {
                        try {
                            count = Math.abs(Integer.parseInt(o));
                        } catch (NumberFormatException ignored) {
                        }
                    }
                    mViewModel.setRepeatCount(count > 0 ? count : null);
                }));

        //Repeat period
        compositeDisposable.add(RxTextView.textChanges(mPeriodEditText)
                .debounce(Settings.SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribe(o -> {
                    int period = 0;
                    if (o.length() > 0) {
                        try {
                            period = Math.abs(Integer.parseInt(o));
                        } catch (NumberFormatException ignored) {
                        }
                    }
                    mViewModel.setRepeatPeriod(period > 0 ? period : null);
                }));

        return view;
    }

    @Override
    public void onDestroyView() {
        if (mUnbinder != null) {
            mUnbinder.unbind();
        }

        super.onDestroyView();
    }

    @OnItemSelected(R.id.recurring_edit_template)
    void templateSelected(int pos) {
        //Shifting forward for 1 to match ScheduleType to position
        //ScheduleType starts from None value, but the list shows items from Once, which has value 1
        ScheduleType scheduleType = ScheduleType.fromInt(pos + 1);
        mViewModel.setScheduleType(scheduleType);
    }

    @OnItemSelected({R.id.recurring_edit_single_day_of_week, R.id.recurring_edit_week_of_month})
    void dayOfWeekOrWeekOfMonthSelected() {
        int dayOfWeek = mDayOfWeekSpinner.getSelectedItemPosition();
        int weekPosition = mWeekOfMonthSpinner.getSelectedItemPosition();
        int repeatPeriod = (dayOfWeek % 7) & 0xFF + ((weekPosition & 0xFF) >> 8);
        mViewModel.setRepeatPeriod(repeatPeriod > 0 ? repeatPeriod : null);
    }

    @OnCheckedChanged(R.id.recurring_edit_business_days_only)
    void businessDaysOnlyChecked(boolean flag) {
        mViewModel.setBusinessDaysOnly(flag);
    }

    @OnCheckedChanged(R.id.recurring_edit_execute_automatically)
    void executeAutomaticallyChecked(boolean flag) {
        mViewModel.setExecuteAutomatically(flag);
    }

    @OnCheckedChanged(R.id.recurring_edit_generate_number)
    void generateNumberChecked(boolean flag) {
        mViewModel.setGenerateNumber(flag);
    }
}
