package ru.alexeystarchikov.moneywallet.Dialogs;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.goodiebag.pinview.Pinview;

import ru.alexeystarchikov.moneywallet.R;

public class PINDialogFragment extends DialogFragment implements Pinview.PinViewEventListener {
    private Pinview pinEntryView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        setCancelable(false);
        View view = inflater.inflate(R.layout.dialog_pin, container, false);
        pinEntryView = view.findViewById(R.id.pin_entry_view);
        pinEntryView.setPinViewEventListener(this);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        pinEntryView.requestPinEntryFocus();
    }

    @Override
    public int getTheme() {
        return R.style.DialogTheme;
    }

    @Override
    public void onDataEntered(Pinview pinview, boolean fromUser) {
        if (pinview.getValue().equals("9999")) {
            this.dismiss();
        } else {
            Toast.makeText(getContext(), R.string.prefs_security_incorrect_pin, Toast.LENGTH_LONG).show();
            pinview.clearValue();
        }
    }
}
