package com.pennytrack.app.util;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class Money {

    private static final DecimalFormatSymbols SYMBOLS = DecimalFormatSymbols.getInstance(Locale.US);
    private static final DecimalFormat FULL = new DecimalFormat("#,##0.##", SYMBOLS);
    private static final DecimalFormat SHORT = new DecimalFormat("0.#", SYMBOLS);
    private static final DecimalFormat INPUT = new DecimalFormat("0.##", SYMBOLS);

    private Money() {
    }

    public static String format(double amount) {
        String sign = amount < 0 ? "-" : "";
        return sign + "Rs. " + FULL.format(Math.abs(amount));
    }

    public static String signed(double amount, boolean positive) {
        return (positive ? "+" : "-") + "Rs. " + FULL.format(Math.abs(amount));
    }

    public static String plain(double amount) {
        return FULL.format(amount);
    }

    public static String forInput(double amount) {
        return INPUT.format(amount);
    }

    public static String compact(double amount) {
        double abs = Math.abs(amount);
        String sign = amount < 0 ? "-" : "";
        if (abs >= 1_000_000) {
            return sign + SHORT.format(abs / 1_000_000) + "M";
        }
        if (abs >= 1_000) {
            return sign + SHORT.format(abs / 1_000) + "k";
        }
        return sign + SHORT.format(abs);
    }

    public static Double parse(String raw) {
        if (raw == null) {
            return null;
        }
        String cleaned = raw.replace(",", "").trim();
        if (cleaned.isEmpty()) {
            return null;
        }
        try {
            double value = Double.parseDouble(cleaned);
            if (Double.isNaN(value) || Double.isInfinite(value)) {
                return null;
            }
            return value;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static int percent(double part, double whole) {
        if (whole <= 0) {
            return 0;
        }
        return (int) Math.round(part / whole * 100);
    }
}
