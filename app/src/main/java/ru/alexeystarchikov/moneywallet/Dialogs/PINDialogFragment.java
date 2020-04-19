package ru.alexeystarchikov.moneywallet.Dialogs;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import ru.alexeystarchikov.moneywallet.R;

public class PINDialogFragment extends DialogFragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        setCancelable(false);
        View view = inflater.inflate(R.layout.dialog_pin, container, false);
        view.findViewById(R.id.button).setOnClickListener(v -> dismiss());
        return view;
    }

    @Override
    public int getTheme() {
        return R.style.DialogTheme;
    }
}
