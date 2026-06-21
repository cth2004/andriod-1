package com.example.trace.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class DateUtils {

    private static final SimpleDateFormat DATE_TIME =
            new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
    private static final SimpleDateFormat DATE_FULL =
            new SimpleDateFormat("yyyy年MM月dd日 EEEE", Locale.CHINA);
    private static final SimpleDateFormat DATE_SHORT =
            new SimpleDateFormat("MM月dd日", Locale.CHINA);
    private static final SimpleDateFormat MONTH_DAY =
            new SimpleDateFormat("MM月dd日 E", Locale.CHINA);

    private DateUtils() {
    }

    public static String formatDateTime(long millis) {
        return DATE_TIME.format(new Date(millis));
    }

    public static String formatDateFull(long millis) {
        return DATE_FULL.format(new Date(millis));
    }

    public static String formatMonthDay(long millis) {
        return MONTH_DAY.format(new Date(millis));
    }

    public static String formatDayKey(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        return String.format(Locale.CHINA, "%04d-%02d-%02d",
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH));
    }

    public static String formatDayHeader(long millis) {
        return DATE_FULL.format(new Date(millis));
    }

    public static long startOfDay(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    public static long filterStartMillis(String filter) {
        Calendar cal = Calendar.getInstance();
        switch (filter) {
            case "day":
                return startOfDay(System.currentTimeMillis());
            case "week":
                cal.add(Calendar.DAY_OF_YEAR, -7);
                return cal.getTimeInMillis();
            case "month":
                cal.add(Calendar.DAY_OF_YEAR, -30);
                return cal.getTimeInMillis();
            case "year":
                cal.add(Calendar.DAY_OF_YEAR, -365);
                return cal.getTimeInMillis();
            default:
                return 0L;
        }
    }

    public static String formatDurationMinutes(int minutes) {
        int hours = minutes / 60;
        int mins = minutes % 60;
        if (hours > 0) {
            return hours + "小时" + mins + "分钟";
        }
        return mins + "分钟";
    }
}
