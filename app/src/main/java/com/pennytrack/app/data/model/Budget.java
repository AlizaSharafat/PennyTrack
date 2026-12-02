package com.pennytrack.app.data.model;

import java.time.YearMonth;
import java.util.Locale;

public class Budget {

    public static final int LEVEL_OK = 0;
    public static final int LEVEL_NEAR = 1;
    public static final int LEVEL_OVER = 2;

    public String id;
    public String categoryId;
    public String categoryName;
    public String categoryIcon;
    public int month;
    public int year;
    public double amount;
    public double spent;
    public long createdAt;
    public long updatedAt;

    public static String makeId(String categoryId, int month, int year) {
        return categoryId + "_" + year + "_" + String.format(Locale.US, "%02d", month);
    }

    public YearMonth yearMonth() {
        return YearMonth.of(year, month);
    }

    public double remaining() {
        return amount - spent;
    }

    public int percent() {
        if (amount <= 0) {
            return spent > 0 ? 100 : 0;
        }
        return (int) Math.round(spent / amount * 100);
    }

    public int level() {
        if (amount <= 0) {
            return spent > 0 ? LEVEL_OVER : LEVEL_OK;
        }
        double ratio = spent / amount;
        if (ratio >= 1.0) {
            return LEVEL_OVER;
        }
        if (ratio >= 0.8) {
            return LEVEL_NEAR;
        }
        return LEVEL_OK;
    }

    public String displayName() {
        return categoryName == null || categoryName.isEmpty() ? "Uncategorized" : categoryName;
    }
}
