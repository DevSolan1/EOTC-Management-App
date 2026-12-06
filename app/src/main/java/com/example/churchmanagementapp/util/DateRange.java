package com.example.churchmanagementapp.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public final class DateRange {
    private static final SimpleDateFormat ISO = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

    private DateRange() {
    }

    public static String today() {
        return ISO.format(Calendar.getInstance().getTime());
    }

    public static String weekStart() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_WEEK, calendar.getFirstDayOfWeek());
        return ISO.format(calendar.getTime());
    }

    public static String weekEnd() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_WEEK, calendar.getFirstDayOfWeek());
        calendar.add(Calendar.DAY_OF_MONTH, 6);
        return ISO.format(calendar.getTime());
    }

    public static String monthStart() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_MONTH, 1);
        return ISO.format(calendar.getTime());
    }

    public static String monthEnd() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.DAY_OF_MONTH, calendar.getActualMaximum(Calendar.DAY_OF_MONTH));
        return ISO.format(calendar.getTime());
    }
}
