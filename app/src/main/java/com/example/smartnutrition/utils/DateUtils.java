package com.example.smartnutrition.utils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Date/time formatting utilities.
 */
public class DateUtils {

    private static final SimpleDateFormat TIME_FMT =
            new SimpleDateFormat("HH:mm", Locale.getDefault());

    private static final SimpleDateFormat DATE_TIME_FMT =
            new SimpleDateFormat("MM-dd HH:mm", Locale.getDefault());

    private static final SimpleDateFormat FULL_FMT =
            new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());

    /**
     * Format a timestamp to "HH:mm".
     */
    public static String formatTime(long timestamp) {
        return TIME_FMT.format(new Date(timestamp));
    }

    /**
     * Format a timestamp to "MM-dd HH:mm".
     */
    public static String formatDateTime(long timestamp) {
        return DATE_TIME_FMT.format(new Date(timestamp));
    }

    /**
     * Format a timestamp to "yyyy-MM-dd HH:mm:ss".
     */
    public static String formatFull(long timestamp) {
        return FULL_FMT.format(new Date(timestamp));
    }

    /**
     * Get start-of-day (00:00:00.000) timestamp for a given timestamp.
     */
    public static long getStartOfDay(long timestamp) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(timestamp);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    /**
     * Get end-of-day (23:59:59.999) timestamp for a given timestamp.
     */
    public static long getEndOfDay(long timestamp) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(timestamp);
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        return cal.getTimeInMillis();
    }
}
