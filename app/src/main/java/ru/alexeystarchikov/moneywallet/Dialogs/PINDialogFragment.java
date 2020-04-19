package ru.alexeystarchikov.moneywallet.Dialogs;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import ru.alexeystarchikov.moneywallet.R;

public class PINDialogFragment extends DialogFragment implements View.OnKeyListener {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        setCancelable(false);
        View view = inflater.inflate(R.layout.dialog_pin, container, false);
        view.setOnKeyListener(this);
//        view.findViewById(R.id.button).setOnClickListener(v -> dismiss());
        return view;
    }

    @Override
    public int getTheme() {
        return R.style.DialogTheme;
    }

    @Override
    public boolean onKey(View v, int keyCode, KeyEvent event) {
//        if (keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9) {
//            viewModel.inputDigit(keyCode - KeyEvent.KEYCODE_0);
//            return true;
//        } else if (keyCode >= KeyEvent.KEYCODE_NUMPAD_0 && keyCode <= KeyEvent.KEYCODE_NUMPAD_9) {
//            viewModel.inputDigit(keyCode - KeyEvent.KEYCODE_NUMPAD_9);
//            return true;
//        } else if (keyCode == KeyEvent.KEYCODE_DEL) {
//            viewModel.back();
//            return true;
//        }
        return false;
    }
}
