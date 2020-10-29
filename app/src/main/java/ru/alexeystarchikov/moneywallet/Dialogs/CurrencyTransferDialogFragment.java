package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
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

import io.reactivex.rxjava3.core.Maybe;
import ru.alexeystarchikov.moneywallet.dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Dialogs.ViewModels.CurrencyConvertViewModel;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.databinding.DialogCurrencyTransferBinding;
import ru.alexeystarchikov.moneywallet.rxExtensions.RxTextView;
import ru.alexeystarchikov.moneywallet.rxExtensions.RxView;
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
    private DialogCurrencyTransferBinding binding;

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
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        binding = DialogCurrencyTransferBinding.inflate(LayoutInflater.from(getContext()), null, false);
        setupView();

        AlertDialog dialog = new AlertDialog.Builder(getContext())
            .setTitle(R.string.currency_transfer)
            .setView(binding.getRoot())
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

        mViewModel.sourceCurrencyTitle().observe(activity, x -> binding.currencyFrom.setText(x));
        mViewModel.destCurrencyTitle().observe(activity, x -> binding.currencyDest.setText(x));

        mViewModel.currencyCode().observe(activity, x -> binding.destCurrencyOne.setText(x));
        mViewModel.rateText().observe(activity, text -> {
            String oldText = binding.destAmountSourceCurrency.getText() != null ? binding.destAmountSourceCurrency.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                binding.destAmountSourceCurrency.setText(text);
            }
        });
        mViewModel.rateCode().observe(activity, x -> binding.sourceCurrencyMany.setText(x));

        mViewModel.sourceAmountText().observe(activity, x -> binding.sourceAmountSourceCurrency.setText(x));
        mViewModel.sourceCode().observe(activity, x -> binding.sourceCurrencyOne.setText(x));
        mViewModel.destAmountText().observe(activity, text -> {
            String oldText = binding.destAmountDestCurrency.getText() != null ? binding.destAmountDestCurrency.getText().toString() : null;
            if (StringUtils.textChanged(text, oldText)) {
                binding.destAmountDestCurrency.setText(text);
            }
        });
        mViewModel.destCode().observe(activity, x -> binding.destCurrencyMany.setText(x));
    }

    private void refreshRate() {
        new CurrencyListService().getRate(mViewModel.sourceCode().getValue(), mViewModel.destCode().getValue())
            .doOnSuccess(rateInfo -> {
                if (rateInfo != null) {
                    mViewModel.updateRate(rateInfo);
                } else {
                    Toast.makeText(getContext(), "Rate for " + mViewModel.sourceCode().getValue() + " not found", Toast.LENGTH_LONG).show();
                }
            })
            .subscribe();
    }

    private void setupView() {
        RxTextView.textChanges(binding.destAmountSourceCurrency)
            .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
            .distinctUntilChanged()
            .doOnNext(mViewModel::updateRate)
            .subscribe();
        RxTextView.textChanges(binding.destAmountDestCurrency)
            .debounce(SEARCH_DELAY, TimeUnit.MILLISECONDS)
            .distinctUntilChanged()
            .doOnNext(mViewModel::updateAmount)
            .subscribe();

        RxView.clickEvents(binding.refreshButton).doOnNext(x -> refreshRate()).subscribe();
    }
}
