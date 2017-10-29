package ru.alexeystarchikov.moneywallet.helpers;

import android.content.Context;

import java.util.Date;
import java.util.regex.Pattern;

import ru.alexeystarchikov.moneywallet.R;

/**
 * Created by alexe on 29.10.2017.
 */

public class MemoTemplatesHelper {

    public static boolean containsTemplate(Context content, String input) {
        String template = String.format("\\{(DAY|MONTH|YEAR|%s|%s|%s)\\s*([+-]?)\\s*(\\d*)\\}",
                content.getString(R.string.template_day),
                content.getString(R.string.template_month),
                content.getString(R.string.template_year)
        );
        return Pattern.compile(template, Pattern.CASE_INSENSITIVE).matcher(input).matches();
    }

    public static String processTemplates(Context content, String input, Date date) {
        return input;
    }

}
