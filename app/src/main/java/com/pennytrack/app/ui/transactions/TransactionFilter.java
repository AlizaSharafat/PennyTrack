package com.pennytrack.app.ui.transactions;

import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.util.DateUtil;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class TransactionFilter {

    public static final int SORT_NEWEST = 0;
    public static final int SORT_OLDEST = 1;
    public static final int SORT_AMOUNT_HIGH = 2;
    public static final int SORT_AMOUNT_LOW = 3;

    public String query = "";
    public String categoryId;
    public String categoryName;
    public YearMonth month;
    public Long date;
    public int sort = SORT_NEWEST;

    public boolean hasFilters() {
        return categoryId != null || month != null || date != null;
    }

    public boolean isActive() {
        return hasFilters() || !query.isEmpty();
    }

    public boolean groupsByDay() {
        return sort == SORT_NEWEST || sort == SORT_OLDEST;
    }

    public void clearFilters() {
        categoryId = null;
        categoryName = null;
        month = null;
        date = null;
    }

    public List<Transaction> apply(List<Transaction> source) {
        String needle = query.trim().toLowerCase(Locale.getDefault());
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : source) {
            if (!needle.isEmpty()) {
                String description = t.description == null ? "" : t.description.toLowerCase(Locale.getDefault());
                String category = t.displayCategory().toLowerCase(Locale.getDefault());
                if (!description.contains(needle) && !category.contains(needle)) {
                    continue;
                }
            }
            if (categoryId != null && !categoryId.equals(t.categoryId)) {
                continue;
            }
            if (month != null && !month.equals(DateUtil.monthOf(t.date))) {
                continue;
            }
            if (date != null && date != t.date) {
                continue;
            }
            result.add(t);
        }
        Collections.sort(result, comparator());
        return result;
    }

    private Comparator<Transaction> comparator() {
        Comparator<Transaction> newest = (a, b) -> {
            int byDate = Long.compare(b.date, a.date);
            return byDate != 0 ? byDate : Long.compare(b.createdAt, a.createdAt);
        };
        switch (sort) {
            case SORT_OLDEST:
                return (a, b) -> {
                    int byDate = Long.compare(a.date, b.date);
                    return byDate != 0 ? byDate : Long.compare(a.createdAt, b.createdAt);
                };
            case SORT_AMOUNT_HIGH:
                return (a, b) -> {
                    int byAmount = Double.compare(b.amount, a.amount);
                    return byAmount != 0 ? byAmount : newest.compare(a, b);
                };
            case SORT_AMOUNT_LOW:
                return (a, b) -> {
                    int byAmount = Double.compare(a.amount, b.amount);
                    return byAmount != 0 ? byAmount : newest.compare(a, b);
                };
            default:
                return newest;
        }
    }

    public static List<YearMonth> monthsIn(List<Transaction> source) {
        Set<YearMonth> months = new LinkedHashSet<>();
        months.add(YearMonth.now());
        for (Transaction t : source) {
            months.add(DateUtil.monthOf(t.date));
        }
        List<YearMonth> list = new ArrayList<>(months);
        Collections.sort(list, Collections.reverseOrder());
        return list;
    }
}
