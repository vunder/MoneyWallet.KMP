package ru.alexeystarchikov.moneywallet;

import androidx.appcompat.app.AppCompatActivity;
import butterknife.ButterKnife;

import android.os.Bundle;

public class ScanQRCodeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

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
