package ru.alexeystarchikov.moneywallet.Models;

import androidx.room.TypeConverter;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DateTypeConverter {

    private static SimpleDateFormat simpleDate =  new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

    @TypeConverter
    public static Date toDate(String value) {
        try {
            return value == null ? null : simpleDate.parse(value);
        } catch (ParseException e) {
            Map<String, String> properties = new HashMap<String, String>({{
                put("Source", "DateTypeConverter.toDate");
                put("value", value);
                put("simpleDate", simpleDate);
            }});
            Crashes.trackError(e, properties, null);
            return null;
        }
    }

    @TypeConverter
    public static String toString(Date value) {
        return value == null ? null : simpleDate.format(value);
    }

}
