package ru.alexeystarchikov.moneywallet.helpers;

import android.content.Context;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ru.alexeystarchikov.moneywallet.R;
import ru.alexeystarchikov.moneywallet.StringUtils;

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
        if (StringUtils.isEmpty(input)) {
            return null;
        }
        
        String result = input;
        result = Pattern
                .compile(String.format("\\{(DATE|%s)\\}", content.getString(R.string.template_date)), Pattern.CASE_INSENSITIVE)
                .matcher(result)
                .replaceAll(DateFormat.getDateInstance().format(date));
        result = Pattern
                .compile(String.format("\\{(TIME|%s)\\}", content.getString(R.string.template_time)), Pattern.CASE_INSENSITIVE)
                .matcher(result)
                .replaceAll(DateFormat.getTimeInstance(DateFormat.SHORT).format(date));

        String template = String.format("\\{(DAY|MONTH|YEAR|%s|%s|%s)\\s*([+-]?)\\s*(\\d*)\\}",
                content.getString(R.string.template_day),
                content.getString(R.string.template_month),
                content.getString(R.string.template_year)
        );
        Matcher matcher = Pattern.compile(template, Pattern.CASE_INSENSITIVE).matcher(result);
        while (matcher.find() && matcher.groupCount() > 2) {
            String replacement = "";
            int shift = 0;
            if (matcher.group(3).length() > 0) {
                shift = Integer.parseInt(matcher.group(3));
                if (matcher.group(2).equals("-")) {
                    shift = -shift;
                }
            }
            String pattern = matcher.group(1).toUpperCase();
            Calendar calendar = Calendar.getInstance(Locale.getDefault());
            calendar.setTime(date);
            if (pattern.equals("DAY") || pattern.equals(content.getString(R.string.template_day))) {
                calendar.add(Calendar.DATE, shift);
                replacement = new SimpleDateFormat("dd", Locale.getDefault()).format(calendar.getTime());
            }
            if (pattern.equals("MONTH") || pattern.equals(content.getString(R.string.template_month))) {
                calendar.add(Calendar.MONTH, shift);
                replacement = new SimpleDateFormat("MMMM", Locale.getDefault()).format(calendar.getTime());
            }
            if (pattern.equals("YEAR") || pattern.equals(content.getString(R.string.template_year))) {
                calendar.add(Calendar.YEAR, shift);
                replacement = new SimpleDateFormat("yyyy", Locale.getDefault()).format(calendar.getTime());
            }
            result = result.replace(matcher.group(), replacement);
        }

        return result;
    }

}
