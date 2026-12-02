package com.pennytrack.app.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class DateUtil {

    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US);
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("MMM d", Locale.US);
    private static final DateTimeFormatter WITH_YEAR = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US);
    private static final DateTimeFormatter MONTH_YEAR = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.US);
    private static final DateTimeFormatter MONTH_YEAR_SHORT = DateTimeFormatter.ofPattern("MMM yyyy", Locale.US);
    private static final DateTimeFormatter MONTH_NAME = DateTimeFormatter.ofPattern("MMMM", Locale.US);
    private static final DateTimeFormatter MONTH_ABBR = DateTimeFormatter.ofPattern("MMM", Locale.US);

    private DateUtil() {
    }

    public static long today() {
        return LocalDate.now().toEpochDay();
    }

    public static LocalDate toDate(long epochDay) {
        return LocalDate.ofEpochDay(epochDay);
    }

    public static YearMonth monthOf(long epochDay) {
        return YearMonth.from(LocalDate.ofEpochDay(epochDay));
    }

    public static long monthStart(YearMonth month) {
        return month.atDay(1).toEpochDay();
    }

    public static long monthEnd(YearMonth month) {
        return month.atEndOfMonth().toEpochDay();
    }

    public static String full(long epochDay) {
        return FULL.format(toDate(epochDay));
    }

    public static String friendly(long epochDay) {
        LocalDate date = toDate(epochDay);
        LocalDate now = LocalDate.now();
        if (date.equals(now)) {
            return "Today";
        }
        if (date.equals(now.minusDays(1))) {
            return "Yesterday";
        }
        if (date.getYear() == now.getYear()) {
            return SHORT.format(date);
        }
        return FULL.format(date);
    }

    public static String header(long epochDay) {
        LocalDate date = toDate(epochDay);
        LocalDate now = LocalDate.now();
        if (date.equals(now)) {
            return ("Today, " + SHORT.format(date)).toUpperCase(Locale.US);
        }
        if (date.equals(now.minusDays(1))) {
            return ("Yesterday, " + SHORT.format(date)).toUpperCase(Locale.US);
        }
        return WITH_YEAR.format(date).toUpperCase(Locale.US);
    }

    public static String monthYear(YearMonth month) {
        return MONTH_YEAR.format(month);
    }

    public static String monthYearShort(YearMonth month) {
        return MONTH_YEAR_SHORT.format(month);
    }

    public static String monthName(YearMonth month) {
        return MONTH_NAME.format(month);
    }

    public static String monthAbbr(YearMonth month) {
        return MONTH_ABBR.format(month);
    }

    public static String[] monthNames() {
        String[] names = new String[12];
        for (int i = 0; i < 12; i++) {
            names[i] = MONTH_NAME.format(YearMonth.of(2000, i + 1));
        }
        return names;
    }

    public static String relative(long millis) {
        long diff = System.currentTimeMillis() - millis;
        long minutes = diff / 60000L;
        if (minutes < 1) {
            return "Just now";
        }
        if (minutes < 60) {
            return minutes + "m ago";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + "h ago";
        }
        long days = hours / 24;
        if (days < 7) {
            return days + "d ago";
        }
        return FULL.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate());
    }

    public static String greeting() {
        int hour = LocalTime.now().getHour();
        if (hour < 12) {
            return "Good morning";
        }
        if (hour < 17) {
            return "Good afternoon";
        }
        return "Good evening";
    }
}
