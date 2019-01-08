package ru.alexeystarchikov.moneywallet.helpers;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.text.TextUtils;
import android.util.Log;

import java.math.BigDecimal;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

import androidx.fragment.app.Fragment;
import ru.alexeystarchikov.moneywallet.TransactionActivity;

public class ScannerHelper {
    public static void startScanActivity(Fragment fragment) {
//                    Intent intent = new Intent(getContext(), ScanQRCodeActivity.class);
//                    startActivity(intent);
        try {
            Intent intent = new Intent("com.google.zxing.client.android.SCAN");
            intent.putExtra("SCAN_MODE", "QR_CODE_MODE"); // "PRODUCT_MODE for bar codes

            fragment.startActivityForResult(intent, 0);
        } catch (Exception e) {
            Uri marketUri = Uri.parse("market://details?id=com.google.zxing.client.android");
            Intent marketIntent = new Intent(Intent.ACTION_VIEW, marketUri);
            fragment.startActivity(marketIntent);
        }
    }

    public static void processScanResult(Fragment fragment, int requestCode, int resultCode, Intent data) {
        if (requestCode == 0 && resultCode == Activity.RESULT_OK) {
            String format = data.getStringExtra("SCAN_RESULT_FORMAT");
            if (format.toUpperCase().compareTo("QR_CODE") == 0) {
                String contents = data.getStringExtra("SCAN_RESULT");
                String[] items = TextUtils.split(contents, "&");
                Date date = Calendar.getInstance(Locale.getDefault()).getTime();
                BigDecimal amount = BigDecimal.ZERO;
                for (String item : items) {
                    String[] pair = TextUtils.split(item, "=");
                    if (pair.length > 1) {
                        if (pair[0].toLowerCase().compareTo("t") == 0) {
                            String pattern = "yyyyMMdd'T'HHmm";
                            date = new SimpleDateFormat(pattern, Locale.getDefault()).parse(pair[1], new ParsePosition(0));
                        } else if (pair[0].toLowerCase().compareTo("s") == 0) {
                            amount = BigDecimal.valueOf(Double.parseDouble(pair[1]));
                        }
                    }
                }

                Intent transactionIntent = TransactionActivity.newIntent(fragment.getContext(), date, amount);
                fragment.startActivity(transactionIntent);
            }
        }
    }
}
