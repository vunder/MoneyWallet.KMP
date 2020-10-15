package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.AlertDialog;
import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;

import com.google.android.material.textfield.TextInputEditText;

import org.jetbrains.annotations.Contract;

import javax.inject.Inject;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import io.reactivex.rxjava3.core.Maybe;
import io.reactivex.rxjava3.disposables.Disposable;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.models.Receiver;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.RxExtentions.RxTextView;
import ru.alexeystarchikov.moneywallet.StringUtils;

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

    private void setOnReceiverDialogListener(OnReceiverDialogListener listener) {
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
    private int mId;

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

        if (getArguments() != null) {
            mId = getArguments().getInt(ARG_RECEIVER_ID, 0);
            if (mId > 0) {
                Receiver receiver = mDatabase.getReceiverDao().get(mId);
                mNameInput.setText(receiver.getName());
                mDescriptionInput.setText(receiver.getDescription());
            }
        }
        setupDialog();

        AlertDialog dialog = new AlertDialog.Builder(getContext())
                .setCancelable(false)
                .setOnCancelListener(dialogInterface -> raiseReceiver(null))
                .setPositiveButton(R.string.dialog_save, null)
                .setNegativeButton(R.string.dialog_cancel, null)
                .setTitle(mId > 0 ? R.string.receiver_edit_receiver : R.string.receiver_new_receiver)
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
        mDisposable.dispose();
        super.onDestroy();
    }

    @Nullable
    @Contract(pure = true)
    private Receiver saveReceiver() {
        if (StringUtils.isEmpty(mNameInput.getText().toString())) {
            mNameInput.setError(getString(R.string.receiver_name_empty_error));
            return null;
        } else {
            mNameInput.setError(null);
        }

        String name = mNameInput.getText().toString();
        String description = mDescriptionInput.getText().toString();

        Receiver receiver;
        if (mId > 0) {
            receiver = mDatabase.getReceiverDao().get(mId);
        } else {
            receiver = new Receiver(name);
        }
        receiver.setName(name);
        if (!StringUtils.isEmpty(description)) {
            receiver.setDescription(description);
        }
        if (mId > 0) {
            mDatabase.getReceiverDao().update(receiver);
        } else {
            receiver.setId((int) mDatabase.getReceiverDao().add(receiver));
        }
        return receiver;
    }

}
