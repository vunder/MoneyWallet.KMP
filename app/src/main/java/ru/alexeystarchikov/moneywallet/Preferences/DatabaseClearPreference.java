package ru.alexeystarchikov.moneywallet.Preferences;

import android.app.Activity;
import android.content.Context;
import android.preference.DialogPreference;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ProgressBar;

import javax.inject.Inject;

import butterknife.BindView;
import butterknife.ButterKnife;
import butterknife.Unbinder;
import ru.alexeystarchikov.moneywallet.Dagger.App;
import ru.alexeystarchikov.moneywallet.Dao.MoneyWalletDatabase;
import ru.alexeystarchikov.moneywallet.R;

public class DatabaseClearPreference extends DialogPreference {
    public DatabaseClearPreference(Context context, AttributeSet attrs) {
        super(context, attrs);

        setDialogLayoutResource(R.layout.dialog_pref_clear_database);

        ((App)((Activity)getContext()).getApplication()).getAppComponent().inject(this);
    }

    @Inject
    MoneyWalletDatabase mDatabase;

    @BindView(R.id.progressBar)
    ProgressBar mProgressBar;

    private Unbinder unbinder;

    @Override
    protected void onBindDialogView(View view) {
        super.onBindDialogView(view);

        unbinder = ButterKnife.bind(this, view);
    }

    @Override
    protected void onDialogClosed(boolean positiveResult) {
        unbinder.unbind();
        super.onDialogClosed(positiveResult);
    }
}
