package ru.alexeystarchikov.moneywallet.Dialogs;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.preference.PreferenceManager;

import com.goodiebag.pinview.Pinview;

import java.util.concurrent.Executor;

import io.reactivex.Single;
import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.helpers.PreferencesHelper;

public class PINDialogFragment extends DialogFragment implements Pinview.PinViewEventListener {
    public static Single<String> newPin(Boolean canDismiss, FragmentManager fragmentManager) {
        return Single.create(s -> {
            PINDialogFragment fragment = new PINDialogFragment();
            fragment.setPinListener(x -> {
                if (x == null) {
                    fragment.dismiss();
                    s.onError(null);
                } else {
                    fragment.dismiss();
                    s.onSuccess(x);
                }
            });
            Bundle args = new Bundle();
            args.putBoolean(NEW_PIN, true);
            args.putBoolean(CAN_DISMISS, canDismiss);
            fragment.setArguments(args);

            fragmentManager.beginTransaction().add(fragment, "NewPIN").commitNowAllowingStateLoss();
        });
    }

    public static Single<Boolean> askPin(String pin, Boolean canDismiss, boolean biometrics, FragmentManager fragmentManager) {
        return Single.create(s -> {
            PINDialogFragment fragment = new PINDialogFragment();
            fragment.setPinResultListener(x -> {
                fragment.skipDismissLogic = true;
                fragment.dismiss();
                s.onSuccess(x);
            });
            Bundle args = new Bundle();
            args.putBoolean(ASK_PIN, true);
            args.putBoolean(BIOMETRICS, biometrics);
            args.putString(PIN, pin);
            args.putBoolean(CAN_DISMISS, canDismiss);
            fragment.setArguments(args);

            fragmentManager.beginTransaction().add(fragment, "AskPIN").commitNowAllowingStateLoss();
        });
    }

    public static Single<String> changePin(String pin, FragmentManager fragmentManager) {
        return Single.create(s -> {
            PINDialogFragment fragment = new PINDialogFragment();
            fragment.setPinListener(x -> {
                if (x == null) {
                    fragment.dismiss();
                    s.onError(null);
                } else {
                    fragment.dismiss();
                    s.onSuccess(x);
                }
            });
            Bundle args = new Bundle();
            args.putBoolean(CHANGE_PIN, true);
            args.putString(PIN, pin);
            args.putBoolean(CAN_DISMISS, true);
            fragment.setArguments(args);

            fragmentManager.beginTransaction().add(fragment, "ChangesPIN").commitNowAllowingStateLoss();
        });
    }

    private interface PINListener {
        void onPin(String pin);
    }

    private interface PINResultListener {
        void onPin(boolean success);
    }

    private final static String NEW_PIN = "NEW_PIN";
    private final static String ASK_PIN = "ASK_PIN";
    private final static String BIOMETRICS = "BIOMETRICS";
    private final static String CHANGE_PIN = "CHANGE_PIN";
    private final static String PIN = "PIN";
    private final static String CAN_DISMISS = "CAN_DISMISS";

    public PINDialogFragment() {}

    private Pinview pinEntryView;
    private TextView messageTextView;
    private ImageView imageView;
    private PINListener pinListener;
    private PINResultListener pinResultListener;
    private boolean skipDismissLogic;

    private void setPinListener(PINListener listener) {
        this.pinListener = listener;
    }

    private void setPinResultListener(PINResultListener listener) {
        this.pinResultListener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        setCancelable(getArguments() != null && getArguments().getBoolean(CAN_DISMISS));
        View view = inflater.inflate(R.layout.dialog_pin, container, false);
        pinEntryView = view.findViewById(R.id.pin_entry_view);
        pinEntryView.setPinViewEventListener(this);
        messageTextView = view.findViewById(R.id.message);
        imageView = view.findViewById(R.id.image);
        if (getContext() != null
                && PreferenceManager.getDefaultSharedPreferences(getContext()).getBoolean(PreferencesHelper.BIOMETRICS_PROTECTION, false)
                && getArguments() != null && getArguments().getBoolean(ASK_PIN)) {
            BiometricManager biometricManager = BiometricManager.from(getContext());
            if (biometricManager.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS) {
                imageView.setOnClickListener(v -> showBiometrics());
            }
        }
        if (getArguments() != null) {
            if (getArguments().getBoolean(ASK_PIN) || getArguments().getBoolean(CHANGE_PIN))
                messageTextView.setText(R.string.prefs_security_enter_pin);
            else if (getArguments().getBoolean(NEW_PIN))
                messageTextView.setText(R.string.prefs_security_enter_new_pin);
        }

        if (savedInstanceState != null) {
            skipDismissLogic = true;
            dismiss();
        }

        return view;
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        if (!skipDismissLogic && getArguments() != null && getArguments().getBoolean(CAN_DISMISS)) {
            skipDismissLogic = true;
            if (pinListener != null)
                pinListener.onPin(null);
            if (pinResultListener != null)
                pinResultListener.onPin(false);
        }
        if (biometricPrompt != null) {
            biometricPrompt.cancelAuthentication();
            biometricPrompt = null;
        }
        super.onDismiss(dialog);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        dialog.setOnShowListener(di -> {
            boolean biometrics = getArguments() != null && getArguments().getBoolean(BIOMETRICS);
            if (biometrics) {
                showBiometrics();
            } else {
                pinEntryView.requestPinEntryFocus();
            }
        });
        return dialog;
    }

    @Override
    public int getTheme() {
        return R.style.FullScreenDialogTheme;
    }

    @Override
    public void onDataEntered(Pinview pinview, boolean fromUser) {
        if (getArguments() == null) {
            skipDismissLogic = true;
            dismiss();
            return;
        }
        String pin = pinview.getValue();
        if (getArguments().getBoolean(ASK_PIN)) {
            if (pin.equals(getArguments().getString(PIN))) {
                if (pinResultListener != null)
                    pinResultListener.onPin(true);
            } else {
                Toast.makeText(getContext(), R.string.prefs_security_incorrect_pin, Toast.LENGTH_LONG).show();
            }
        } else if (getArguments().getBoolean(NEW_PIN)) {
            if (StringUtils.isEmpty(newPin)) {
                newPin = pin;
                messageTextView.setText(R.string.prefs_security_confirm_pin);
            } else if (pin.equals(newPin)) {
                skipDismissLogic = true;
                if (pinListener != null)
                    pinListener.onPin(pin);
            } else {
                newPin = null;
                messageTextView.setText(R.string.prefs_security_enter_new_pin);
                Toast.makeText(getContext(), R.string.prefs_security_pins_not_equal, Toast.LENGTH_LONG).show();
            }
        } else if (getArguments().getBoolean(CHANGE_PIN)) {
            if (!pinVerified) {
                if (pin.equals(getArguments().getString(PIN))) {
                    pinVerified = true;
                    messageTextView.setText(R.string.prefs_security_enter_new_pin);
                } else {
                    Toast.makeText(getContext(), R.string.prefs_security_incorrect_pin, Toast.LENGTH_LONG).show();
                }
            } else {
                if (StringUtils.isEmpty(newPin)) {
                    newPin = pin;
                    messageTextView.setText(R.string.prefs_security_confirm_pin);
                } else if (pin.equals(newPin)) {
                    skipDismissLogic = true;
                    if (pinListener != null)
                        pinListener.onPin(pin);
                } else {
                    newPin = null;
                    messageTextView.setText(R.string.prefs_security_enter_new_pin);
                    Toast.makeText(getContext(), R.string.prefs_security_pins_not_equal, Toast.LENGTH_LONG).show();
                }
            }
        }
        pinview.clearValue();
    }

    private String newPin;
    private boolean pinVerified;
    private BiometricPrompt biometricPrompt;

    private void showBiometrics() {
        if (getActivity() == null)
            return;

        imageView.setVisibility(View.GONE);
        if (!pinEntryView.getValue().isEmpty())
            pinEntryView.clearValue();
        pinEntryView.clearFocus();

        Executor executor = ContextCompat.getMainExecutor(getActivity());
        biometricPrompt = new BiometricPrompt(this, executor, new BiometricPrompt.AuthenticationCallback() {
            @Override
            public void onAuthenticationSucceeded(@NonNull BiometricPrompt.AuthenticationResult result) {
                super.onAuthenticationSucceeded(result);
                biometricPrompt = null;
                if (pinResultListener != null)
                    pinResultListener.onPin(true);
            }

            @Override
            public void onAuthenticationError(int errorCode, @NonNull CharSequence errString) {
                super.onAuthenticationError(errorCode, errString);
                if (errorCode == BiometricPrompt.ERROR_CANCELED
                        || errorCode == BiometricPrompt.ERROR_USER_CANCELED
                        || errorCode == BiometricPrompt.ERROR_LOCKOUT
                        || errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                    biometricPrompt = null;
                    pinEntryView.requestPinEntryFocus();
                    imageView.setVisibility(View.VISIBLE);
                }
            }
        });
        BiometricPrompt.PromptInfo promptInfo = new BiometricPrompt.PromptInfo.Builder()
                .setTitle(getString(R.string.prefs_security_biometrics_prompt_title))
                .setSubtitle(getString(R.string.prefs_security_biometrics_prompt_subtitle))
                .setNegativeButtonText(getString(R.string.prefs_security_enter_pin))
                .build();
        biometricPrompt.authenticate(promptInfo);
    }
}
