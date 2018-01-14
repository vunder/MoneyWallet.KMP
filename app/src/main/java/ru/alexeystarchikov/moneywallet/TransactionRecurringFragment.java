package ru.alexeystarchikov.moneywallet;

import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.design.widget.TextInputEditText;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Switch;

import java.util.ArrayList;

import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.ScheduleType;
import ru.alexeystarchikov.moneywallet.Models.ScheduledTransaction;

public class TransactionRecurringFragment extends TransactionFragmentBase {

    public static TransactionRecurringFragment newInstance(int transactionId) {
        TransactionRecurringFragment fragment = new TransactionRecurringFragment();
        Bundle args = new Bundle();
        args.putInt(TransactionFragment.ARG_TRANSACTION_ID, transactionId);
        fragment.setArguments(args);
        return fragment;
    }

    private static final String FIELD_TEMPLATE = "TEMPLATE";
    private static final String FIELD_REPEAT_PERIOD = "REPEAT_PERIOD";
    private static final String FIELD_REPEAT_COUNT = "REPEAT_COUNT";
    private static final String FIELD_BUSINESS_DAYS_ONLY = "BUSINESS_DAYS_ONLY";
    private static final String FIELD_EXECUTE_AUTOMATICALLY = "EXECUTE_AUTOMATICALLY";
    private static final String FIELD_GENERATE_NUMBER = "GENERATE_NUMBER";

    private int mScheduledTransactionId;
    private ScheduledTransaction mScheduledTransaction;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            mScheduledTransactionId = getArguments().getInt(TransactionFragment.ARG_TRANSACTION_ID);
        }
        if (mScheduledTransactionId > 0) {
            mScheduledTransaction = MoneyWalletDatabase.getInstance(getContext().getApplicationContext())
                    .getScheduledTransactionDao()
                    .get(mScheduledTransactionId)
            ;
        } else {
            mScheduledTransaction = new ScheduledTransaction();
        }
        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(FIELD_TEMPLATE)) {
                mScheduledTransaction.setType(ScheduleType.fromInt(savedInstanceState.getInt(FIELD_TEMPLATE)));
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
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        outState.putInt(FIELD_TEMPLATE, mScheduledTransaction.getType().getInt());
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

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_transaction_recurring, container, false);

        boolean isPeriodical = mScheduledTransaction.getType() == ScheduleType.EveryNDays ||
                mScheduledTransaction.getType() == ScheduleType.EveryNWeeks ||
                mScheduledTransaction.getType() == ScheduleType.EveryNMonths;
        boolean isRepeatable = mScheduledTransaction.getType() != ScheduleType.Once;

        //Template
        ArrayAdapter<String> templateAdapter = new ArrayAdapter<>(
                getContext(),
                android.R.layout.simple_dropdown_item_1line,
                new String[] {
                        getString(R.string.recurring_template_once),
                        getString(R.string.recurring_template_every_day),
                        getString(R.string.recurring_template_every_n_days),
                        getString(R.string.recurring_template_every_day_of_week),
                        getString(R.string.recurring_template_every_n_weeks),
                        getString(R.string.recurring_template_every_day_of_month),
                        getString(R.string.recurring_template_every_n_moths),
                        getString(R.string.recurring_template_every_last_day_of_month),
                        getString(R.string.recurring_template_every_day_of_year),
                        getString(R.string.recurring_template_every_days_of_week),
                        getString(R.string.recurring_template_every_some_day_of_week_of_month),
                        getString(R.string.recurring_template_every_first_business_day_of_month),
                        getString(R.string.recurring_template_every_last_business_day_of_month)
                }
        );
        Spinner templateSpinner = view.findViewById(R.id.recurring_edit_template);
        templateSpinner.setAdapter(templateAdapter);
        templateSpinner.setSelection(mScheduledTransaction.getType().getInt() - 1);
        templateSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> adapterView, View view, int pos, long id) {
                mScheduledTransaction.setType(ScheduleType.fromInt(pos + 1));
            }

            @Override
            public void onNothingSelected(AdapterView<?> adapterView) {

            }
        });
        //Repeat period
        TextInputEditText periodEditText = view.findViewById(R.id.recurring_edit_period);
        view.findViewById(R.id.recurring_edit_period_layout).setVisibility(isPeriodical ? View.VISIBLE : View.GONE);
        periodEditText.setVisibility(isPeriodical ? View.VISIBLE : View.GONE);
        periodEditText.setText(
                mScheduledTransaction.getRepeatPeriod() != null ?
                        Integer.toString(mScheduledTransaction.getRepeatPeriod()) :
                        ""
        );
        //Repeat count
        TextInputEditText countEditText = view.findViewById(R.id.recurring_edit_repeat_count);
        view.findViewById(R.id.recurring_edit_repeat_count_layout).setVisibility(isRepeatable ? View.VISIBLE : View.GONE);
        countEditText.setVisibility(isRepeatable ? View.VISIBLE : View.GONE);
        countEditText.setText(
                mScheduledTransaction.getRepeatCount() != null ?
                        Integer.toString(mScheduledTransaction.getRepeatCount()) :
                        ""
        );
        //Business days
        Switch businessDaysSwitch = view.findViewById(R.id.recurring_edit_business_days_only);
        businessDaysSwitch.setChecked(mScheduledTransaction.isBusinessDaysOnly());
        //Execute automatically
        Switch executeAutomaticallySwitch = view.findViewById(R.id.recurring_edit_execute_automatically);
        executeAutomaticallySwitch.setChecked(mScheduledTransaction.isExecuteAutomatically());
        //Generate number
        Switch generateNumberSwitch = view.findViewById(R.id.recurring_edit_generate_number);
        generateNumberSwitch.setChecked(mScheduledTransaction.isGenerateNumber());

        return view;
    }

    @Override
    public boolean canSave() {
        return true;
    }

    @Override
    public int saveTransaction(int transactionId) {
        return transactionId;
    }

}
