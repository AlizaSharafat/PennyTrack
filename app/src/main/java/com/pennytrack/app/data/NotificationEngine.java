package com.pennytrack.app.data;

import com.pennytrack.app.data.model.AppNotification;
import com.pennytrack.app.data.model.Budget;
import com.pennytrack.app.data.model.CategoryTotal;
import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.util.DateUtil;
import com.pennytrack.app.util.Money;

import java.time.YearMonth;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

final class NotificationEngine {

    private static final double NEAR_LIMIT = 0.8;
    private static final double INSIGHT_GROWTH = 1.3;
    private static final double INSIGHT_MIN_DIFFERENCE = 500;

    private NotificationEngine() {
    }

    static void evaluate(FinanceRepository repository, Collection<YearMonth> changedMonths) {
        if (repository.uid().isEmpty()) {
            return;
        }
        YearMonth current = YearMonth.now();
        Set<YearMonth> months = new LinkedHashSet<>();
        months.add(current);
        months.addAll(changedMonths);
        for (YearMonth month : months) {
            checkBudgets(repository, month);
        }
        checkReminder(repository, current);
        checkInsights(repository, current);
    }

    private static void checkBudgets(FinanceRepository repository, YearMonth month) {
        for (Budget budget : repository.getBudgets(month)) {
            if (budget.amount <= 0) {
                continue;
            }
            double ratio = budget.spent / budget.amount;
            String period = DateUtil.monthYear(month);
            if (ratio >= 1.0) {
                double over = budget.spent - budget.amount;
                String message = "You have spent " + Money.format(budget.spent) + " of your "
                        + Money.format(budget.amount) + " " + budget.displayName() + " budget for " + period
                        + (over > 0 ? ", " + Money.format(over) + " over the limit." : ".");
                create(repository, "over_" + budget.categoryId + "_" + month, AppNotification.TYPE_BUDGET_OVER,
                        budget.displayName() + " budget exceeded", message, budget.categoryId);
            } else if (ratio >= NEAR_LIMIT) {
                String message = budget.percent() + "% of your " + budget.displayName() + " budget is used for "
                        + period + ". " + Money.format(budget.remaining()) + " left.";
                create(repository, "near_" + budget.categoryId + "_" + month, AppNotification.TYPE_BUDGET_NEAR,
                        budget.displayName() + " budget at " + budget.percent() + "%", message, budget.categoryId);
            }
        }
    }

    private static void checkReminder(FinanceRepository repository, YearMonth current) {
        if (repository.budgetCount(current) > 0 || repository.getCategories(Transaction.DEBIT).isEmpty()) {
            return;
        }
        String period = DateUtil.monthYear(current);
        create(repository, "reminder_" + current, AppNotification.TYPE_REMINDER,
                "Set your budgets for " + period,
                "No category budgets have been set for " + period + " yet. Open the Budget tab to plan your spending limits.",
                null);
    }

    private static void checkInsights(FinanceRepository repository, YearMonth current) {
        YearMonth previous = current.minusMonths(1);
        Map<String, Double> previousTotals = new HashMap<>();
        for (CategoryTotal total : repository.expenseByCategory(previous)) {
            previousTotals.put(total.categoryId, total.amount);
        }
        for (CategoryTotal total : repository.expenseByCategory(current)) {
            Double before = previousTotals.get(total.categoryId);
            if (before == null || before <= 0) {
                continue;
            }
            if (total.amount >= before * INSIGHT_GROWTH && total.amount - before >= INSIGHT_MIN_DIFFERENCE) {
                int growth = (int) Math.round((total.amount - before) / before * 100);
                String message = "You have spent " + Money.format(total.amount) + " on " + total.displayName()
                        + " in " + DateUtil.monthName(current) + " so far, compared with "
                        + Money.format(before) + " in " + DateUtil.monthName(previous) + ".";
                create(repository, "insight_" + total.categoryId + "_" + current, AppNotification.TYPE_INSIGHT,
                        total.displayName() + " spending up " + growth + "%", message, total.categoryId);
            }
        }
    }

    private static void create(FinanceRepository repository, String id, String type, String title,
                               String message, String categoryId) {
        if (repository.notificationExists(id)) {
            return;
        }
        AppNotification notification = new AppNotification();
        notification.id = id;
        notification.type = type;
        notification.title = title;
        notification.message = message;
        notification.categoryId = categoryId;
        notification.read = false;
        repository.insertNotification(notification);
    }
}
