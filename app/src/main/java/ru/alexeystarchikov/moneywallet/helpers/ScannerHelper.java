package ru.alexeystarchikov.moneywallet.helpers;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;

import java.math.BigDecimal;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.StringTokenizer;

import androidx.fragment.app.Fragment;

import com.microsoft.appcenter.crashes.Crashes;

import ru.alexeystarchikov.moneywallet.StringUtils;
import ru.alexeystarchikov.moneywallet.TransactionActivity;

public class ScannerHelper {
    public static final int SCAN_QR_CODE_REQUEST = 999;

    public static void startScanActivity(Fragment fragment) {
//                    Intent intent = new Intent(getContext(), ScanQRCodeActivity.class);
//                    startActivity(intent);
        try {
            Intent intent = new Intent("com.google.zxing.client.android.SCAN");
            intent.putExtra("SCAN_MODE", "QR_CODE_MODE"); // "PRODUCT_MODE for bar codes

            if (fragment.getActivity() != null) {
                fragment.getActivity().startActivityForResult(intent, SCAN_QR_CODE_REQUEST);
            }
        } catch (Exception e) {
            Uri marketUri = Uri.parse("market://details?id=com.google.zxing.client.android");
            Intent marketIntent = new Intent(Intent.ACTION_VIEW, marketUri);
            if (fragment.getActivity() != null) {
                fragment.startActivity(marketIntent);
            }
        }
    }

    public static void processScanResult(Fragment fragment, int requestCode, int resultCode, Intent data) {
        if (requestCode == SCAN_QR_CODE_REQUEST && resultCode == Activity.RESULT_OK) {
            String format = data.getStringExtra("SCAN_RESULT_FORMAT");
            if (!StringUtils.isEmpty(format) && format.toUpperCase().compareTo("QR_CODE") == 0) {
                String scanResult = data.getStringExtra("SCAN_RESULT");
                if (!StringUtils.isEmpty(scanResult)) {
                    String contents = scanResult.trim().replace("\u0000", "");
                    ReceiptInfo info = parseReceipt(contents);

                    if (info == null) {
                        return;
                    }
                    int sign = info.type == 1 ? -1 : 1;
                    Intent transactionIntent = TransactionActivity.newIntent(fragment.getContext(), info.date, BigDecimal.valueOf(info.amount * sign), contents);
                    fragment.startActivity(transactionIntent);
                }
            }
        }
    }

    public static ReceiptInfo parseReceipt(String info) {
        if (!info.contains("&")) {
            Map<String, String> properties = new HashMap<>();
            properties.put("Source", "ScannerHelper.parseReceipt");
            properties.put("Info", info);
            Exception exception = new Exception("Wrong info");
            exception.setStackTrace(Thread.currentThread().getStackTrace());
            Crashes.trackError(exception, properties, null);
            return null;
        }
        StringTokenizer tokens = new StringTokenizer(info, "&");
        ReceiptInfo result = new ReceiptInfo();
        result.date = Calendar.getInstance(Locale.getDefault()).getTime();
        result.amount = 0;
        while (tokens.hasMoreTokens()) {
            StringTokenizer tokenPairs = new StringTokenizer(tokens.nextToken(), "=");
            if (tokenPairs.hasMoreTokens()) {
                String name = tokenPairs.nextToken();
                if (!tokenPairs.hasMoreElements()) {
                    return null;
                }
                String value = tokenPairs.nextToken();
                if (name == null) {
                    continue;
                }
                if (name.toLowerCase().compareTo("t") == 0) {
                    if (value.length() > 13) {
                        value = value.substring(0, 13);
                    }
                    String pattern = "yyyyMMdd'T'HHmm";
                    result.date = new SimpleDateFormat(pattern, Locale.getDefault()).parse(value, new ParsePosition(0));
                } else if (name.toLowerCase().compareTo("s") == 0) {
                    try {
                        result.amount = Double.parseDouble(value);
                    } catch (NumberFormatException ignored) {
                        return null;
                    }
                } else if (name.toLowerCase().compareTo("fn") == 0) {
                    result.fn = value;
                } else if (name.toLowerCase().compareTo("i") == 0) {
                    result.fd = value;
                } else if (name.toLowerCase().compareTo("fp") == 0) {
                    result.fpd = value;
                } else if (name.toLowerCase().compareTo("n") == 0) {
                    result.type = Integer.parseInt(value);
                }
            }
        }
        if (result.date == null) {
            Map<String, String> properties = new HashMap<>();
            properties.put("Source", "ScannerHelper.parseReceipt");
            properties.put("Info", info);
            Exception exception = new Exception("Date is null");
            exception.setStackTrace(Thread.currentThread().getStackTrace());
            Crashes.trackError(exception, properties, null);
            return null;
        }
        if (StringUtils.isEmpty(result.fn)) {
            Map<String, String> properties = new HashMap<>();
            properties.put("Source", "ScannerHelper.parseReceipt");
            properties.put("Info", info);
            Exception exception = new Exception("fn is null");
            exception.setStackTrace(Thread.currentThread().getStackTrace());
            Crashes.trackError(exception, properties, null);
            return null;
        }
        return result;
    }
}
