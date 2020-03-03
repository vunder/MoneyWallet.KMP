package ru.alexeystarchikov.moneywallet;

import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;

import ru.alexeystarchikov.moneywallet.helpers.AppLanguageHelper;
import ru.alexeystarchikov.moneywallet.helpers.AppThemeHelper;

public class ScanQRCodeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        AppThemeHelper.changeTheme(this);
        AppLanguageHelper.changeLanguage(this);

        setContentView(R.layout.activity_scan_qrcode);

        if (null == savedInstanceState) {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                getSupportFragmentManager().beginTransaction()
                        .replace(R.id.container, ScanQRCodeFragment.newInstance())
                        .commit();
            }
        }
    }
}
