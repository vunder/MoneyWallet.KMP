package ru.alexeystarchikov.moneywallet.Dialogs;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.OnClick;
import butterknife.Unbinder;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.ViewModels.CurrencyConvertViewModel;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.services.CurrencyListService;
import ru.alexeystarchikov.moneywallet.StringUtils;

import static ru.alexeystarchikov.moneywallet.Settings.SEARCH_DELAY;

public class CurrencyTransferDialogFragment extends DialogFragment {

    private final static String ARG_AMOUNT = CurrencyTransferDialogFragment.class.getSimpleName() + ".AMOUNT";
    private final static String ARG_SOURCE_CURRENCY = CurrencyTransferDialogFragment.class.getSimpleName() + ".SOURCE_CURRENCY";
    private final static String ARG_DEST_CURRENCY = CurrencyTransferDialogFragment.class.getSimpleName() + ".DEST_CURRENCY";

    public static Maybe<BigDecimal> transfer(FragmentManager fragmentManager, BigDecimal amount,
                                             int sourceCurrencyId, int destCurrencyId) {
        return Maybe.create(source -> {
            CurrencyTransferDialogFragment fragment = new CurrencyTransferDialogFragment();
            Bundle args = new Bundle();
            args.putSerializable(ARG_AMOUNT, amount);
            args.putInt(ARG_SOURCE_CURRENCY, sourceCurrencyId);
            args.putInt(ARG_DEST_CURRENCY, destCurrencyId);
            fragment.setArguments(args);
            fragment.show(fragmentManager, "CurrencyTransferDialogFragment");
            fragment.setOnCurrencyTransferDialogListener(result -> {
                if (result != null) {
                    source.onSuccess(result);
                } else {
                    source.onError(new Exception());
                }
            });
        });
    }

    private interface OnCurrencyTransferDialogListener {
        void onCurrencyTransferDialogListener(BigDecimal amount);
    }

    private OnCurrencyTransferDialogListener mListener;

    private void setOnCurrencyTransferDialogListener(OnCurrencyTransferDialogListener listener) {
        mListener = listener;
    }

    private void raiseAmount(BigDecimal amount) {
        if (mListener != null) {
            mListener.onCurrencyTransferDialogListener(amount);
        }
    }

    @Inject
    MoneyWalletDatabase mDatabase;
    @Inject
    ViewModelProvider.Factory mViewModelFactory;
    private CurrencyConvertViewModel mViewModel;
    private Unbinder mUnbinder;
    private CompositeDisposable mCompositeDisposable = new CompositeDisposable();

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
        mViewModel = new ViewModelProvider(this, mViewModelFactory).get(CurrencyConvertViewModel.class);

        if (savedInstanceState == null && getArguments() != null) {
            Bundle arguments = getArguments();
            mViewModel.init(
                    (BigDecimal) arguments.getSerializable(ARG_AMOUNT),
                    arguments.getInt(ARG_SOURCE_CURRENCY),
                    arguments.getInt(ARG_DEST_CURRENCY));
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
    }

    @NonNull
    @Override
    @SuppressLint("InflateParams")
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_currency_transfer, null, false);
        mUnbinder = ButterKnife.bind(this, view);
        setupView();

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setTitle(R.string.currency_transfer)
                .setView(view)
                .setPositiveButton(R.string.dialog_ok, (di, w) -> raiseAmount(mViewModel.destAmount().getValue()))
                .setNegativeButton(R.string.dialog_cancel, (di, w) -> raiseAmount(null))
                .setCancelable(true)
                .create();
        dialog.setCanceledOnTouchOutside(false);

        return dialog;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        AppCompatActivity activity = (AppCompatActivity) getActivity();
        if (activity == null)
            return;

        mViewModel.sourceCurrencyTitle().observe(activity, x -> mFromTextView.setText(x));
        mViewModel.destCurrencyTitle().observe(activity, x -> mToTextView.setText(x));

        mViewModel.currencyCode().observe(activity, x -> mOneTextView.setText(x));
        mViewModel.rateText().observe(activity, text -> {
            String oldText = mRateTextView.getText() != null ? mRateTextView.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                mRateTextView.setText(text);
            }
        });
        mViewModel.rateCode().observe(activity, x -> mRateCodeTextView.setText(x));

        mViewModel.sourceAmountText().observe(activity, x -> mSecondValueTextView.setText(x));
        mViewModel.sourceCode().observe(activity, x -> mSecondCodeTextView.setText(x));
        mViewModel.destAmountText().observe(activity, text -> {
            String oldText = mSecondDestValueTextView.getText() != null ? mSecondDestValueTextView.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                mSecondDestValueTextView.setText(text);
            }
        });
        mViewModel.destCode().observe(activity, x -> mSecondDestCodeTextView.setText(x));
    }

    @Override
    public void onDestroyView() {
        mUnbinder.unbind();

        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        mCompositeDisposable.dispose();
        super.onDestroy();
    }

    @BindView(R.id.currency_from)
    TextView mFromTextView;
    @BindView(R.id.currency_dest)
    TextView mToTextView;
    @BindView(R.id.dest_currency_one)
    TextView mOneTextView;
    @BindView(R.id.dest_amount_source_currency)
    TextView mRateTextView;
    @BindView(R.id.source_currency_many)
    TextView mRateCodeTextView;
    @BindView(R.id.source_amount_source_currency)
    TextView mSecondValueTextView;
    @BindView(R.id.source_currency_one)
    TextView mSecondCodeTextView;
    @BindView(R.id.dest_amount_dest_currency)
    TextView mSecondDestValueTextView;
    @BindView(R.id.dest_currency_many)
    TextView mSecondDestCodeTextView;

    @OnClick(R.id.refresh_button)
    void refreshRate() {
        mCompositeDisposable.add(new CurrencyListService().getRate(mViewModel.sourceCode().getValue(), mViewModel.destCode().getValue())
                .subscribe(rateInfo -> {
                        if (rateInfo != null) {
                            mViewModel.updateRate(rateInfo);
                        } else {
                            Toast.makeText(getContext(), "Rate for " + mViewModel.sourceCode().getValue() + " not found", Toast.LENGTH_LONG).show();
                        }
                    }));
    }

    private void setupView() {
        mCompositeDisposable.add(RxTextView.textChanges(mRateTextView)
                .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribe(x -> mViewModel.updateRate(x)));
        mCompositeDisposable.add(RxTextView.textChanges(mSecondDestValueTextView)
                .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
                .distinctUntilChanged()
                .subscribe(x -> mViewModel.updateAmount(x)));
    }
}
