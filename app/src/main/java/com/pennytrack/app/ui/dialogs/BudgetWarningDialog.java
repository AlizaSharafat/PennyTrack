package com.pennytrack.app.ui.dialogs;

import android.content.Context;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pennytrack.app.R;
import com.pennytrack.app.data.model.Budget;
import com.pennytrack.app.data.model.Category;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.util.DateUtil;
import com.pennytrack.app.util.Money;

public final class BudgetWarningDialog {

    public interface Listener {
        void onChangeBudget(double newBudget);

        void onProceed();

        void onCancel();
    }

    private BudgetWarningDialog() {
    }

    public static void show(Context context, Category category, Budget budget, double previousSpending,
                            double expenseAmount, double resultingSpending, Listener listener) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_budget_warning, null);
        TextView tvMessage = view.findViewById(R.id.tvWarningMessage);
        LinearLayout rows = view.findViewById(R.id.warningRows);

        String period = DateUtil.monthYear(budget.yearMonth());
        tvMessage.setText(context.getString(R.string.warning_message, category.name, period));

        int red = UiUtil.color(context, R.color.expense_red);
        UiUtil.addRow(rows, context.getString(R.string.warning_budget), Money.format(budget.amount), null);
        UiUtil.addRow(rows, context.getString(R.string.warning_previous), Money.format(previousSpending), null);
        UiUtil.addRow(rows, context.getString(R.string.warning_this_expense), Money.format(expenseAmount), null);
        UiUtil.addRow(rows, context.getString(R.string.warning_resulting), Money.format(resultingSpending), red);
        UiUtil.addRow(rows, context.getString(R.string.warning_over_by), Money.format(resultingSpending - budget.amount), red);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(view)
                .setCancelable(false)
                .setNeutralButton(R.string.warning_change_budget, null)
                .setPositiveButton(R.string.warning_proceed, (d, which) -> listener.onProceed())
                .setNegativeButton(R.string.action_cancel, (d, which) -> listener.onCancel())
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(v ->
                askForNewBudget(context, category, budget, resultingSpending, newBudget -> {
                    dialog.dismiss();
                    listener.onChangeBudget(newBudget);
                })));
        dialog.show();
    }

    private interface AmountListener {
        void onAmount(double amount);
    }

    private static void askForNewBudget(Context context, Category category, Budget budget,
                                        double resultingSpending, AmountListener amountListener) {
        String message = context.getString(R.string.change_budget_message, category.name,
                Money.format(budget.amount), Money.format(resultingSpending));
        InputDialog.show(context,
                context.getString(R.string.warning_change_budget),
                message,
                context.getString(R.string.hint_new_budget),
                Money.forInput(Math.ceil(resultingSpending)),
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL,
                context.getString(R.string.action_update),
                value -> {
                    Double amount = Money.parse(value);
                    if (amount == null || amount <= 0) {
                        return context.getString(R.string.error_amount);
                    }
                    if (amount <= budget.amount) {
                        return context.getString(R.string.error_budget_increase, Money.format(budget.amount));
                    }
                    return null;
                },
                value -> amountListener.onAmount(Money.parse(value)));
    }
}
