package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.support.annotation.NonNull;
import android.support.annotation.Nullable;
import android.support.design.widget.TextInputEditText;
import android.support.v4.app.DialogFragment;
import android.support.v4.app.FragmentManager;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;

import org.jetbrains.annotations.Contract;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.Maybe;
import io.reactivex.disposables.CompositeDisposable;
import io.reactivex.disposables.Disposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.Models.Receiver;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.Utils;


public class ReceiverDialogFragment extends DialogFragment {

    private static final String ARG_RECEIVER_ID = ReceiverDialogFragment.class.getName() + ".RECEIVER_ID";

    public static Maybe<Receiver> edit(FragmentManager fragmentManager, int receiverId) {
        return Maybe.create(source -> {
            ReceiverDialogFragment fragment = new ReceiverDialogFragment();
            Bundle args = new Bundle();
            if (receiverId > 0) {
                args.putInt(ARG_RECEIVER_ID, receiverId);
            }
            fragment.setArguments(args);
            fragment.show(fragmentManager, "ReceiverEditDialog");
            fragment.setOnReceiverDialogListener(receiver -> {
                if (receiver != null) {
                    source.onSuccess(receiver);
                } else {
                    source.onComplete();
                }
            });
        });
    }

    private interface OnReceiverDialogListener {
        void onReceiverDialogListener(Receiver receiver);
    }

    private OnReceiverDialogListener mListener;

    void setOnReceiverDialogListener(OnReceiverDialogListener listener) {
        mListener = listener;
    }

    private void raiseReceiver(Receiver receiver) {
        if (mListener != null) {
            mListener.onReceiverDialogListener(receiver);
        }
    }

    @Inject
    MoneyWalletDatabase mDatabase;
    @BindView(R.id.receiver_name)
    TextInputEditText mNameInput;
    @BindView(R.id.receiver_description)
    TextInputEditText mDescriptionInput;
    private Unbinder mUnbinder;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getActivity() != null) {
            ((App) getActivity().getApplication()).getAppComponent().inject(this);
        }
    }

    @NonNull
    @Override
    @SuppressWarnings("InflateParams")
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        View view = LayoutInflater.from(getContext()).inflate(R.layout.dialog_receiver, null, false);

        mUnbinder = ButterKnife.bind(this, view);
        setupDialog();

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setCancelable(false)
                .setOnCancelListener(dialogInterface -> raiseReceiver(null))
                .setPositiveButton(R.string.dialog_save, null)
                .setNegativeButton(R.string.dialog_cancel, null)
                .setTitle(R.string.receiver_new_receiver)
                .setView(view)
                .create();

        dialog.setOnShowListener(dialogInterface -> {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setOnClickListener(v -> {
                raiseReceiver(null);
                dialogInterface.dismiss();
            });
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                Receiver receiver = saveReceiver();
                if (receiver != null) {
                    raiseReceiver(receiver);
                    dialogInterface.dismiss();
                }
            });
        });
        dialog.setCanceledOnTouchOutside(false);

        return dialog;
    }

    @Override
    public void onDestroyView() {
        mUnbinder.unbind();

        super.onDestroyView();
    }

    private Disposable mDisposable;

    private void setupDialog() {
        mDisposable = RxTextView.textChanges(mNameInput).subscribe(text -> mNameInput.setError(null));
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mDisposable.dispose();
    }

    @Nullable
    @Contract(pure = true)
    private Receiver saveReceiver() {
        if (Utils.isEmpty(mNameInput.getText().toString())) {
            mNameInput.setError(getString(R.string.receiver_name_empty_error));
            return null;
        } else {
            mNameInput.setError(null);
        }

        String name = mNameInput.getText().toString();

        Receiver receiver = new Receiver(name);
        String description = mDescriptionInput.getText().toString();
        if (!Utils.isEmpty(description)) {
            receiver.setDescription(description);
        }
        receiver.setId((int) mDatabase.getReceiverDao().add(receiver));
        return receiver;
    }

}
