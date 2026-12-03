package com.pennytrack.app.ui.transactions;

import com.pennytrack.app.R;
import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.util.DateUtil;
import com.pennytrack.app.util.Money;

import java.time.YearMonth;

public class DebitFragment extends TransactionsFragment {

    public static final String REQUEST_ADD = "request_add_debit";

    @Override
    protected String transactionType() {
        return Transaction.DEBIT;
    }

    @Override
    protected String requestKey() {
        return REQUEST_ADD;
    }

    @Override
    protected int titleRes() {
        return R.string.debit_title;
    }

    @Override
    protected int subtitleRes() {
        return R.string.debit_subtitle;
    }

    @Override
    protected int addLabelRes() {
        return R.string.debit_add;
    }

    @Override
    protected int searchHintRes() {
        return R.string.debit_search_hint;
    }

    @Override
    protected int emptyRes() {
        return R.string.debit_empty;
    }

    @Override
    protected void bindSummary(YearMonth month) {
        double spent = repository.sum(Transaction.DEBIT, month);
        double budget = repository.totalBudget(month);

        tvSummaryLabel.setText(R.string.debit_summary_label);
        tvSummaryAmount.setText(Money.format(spent));
        tvSummaryAmount.setTextColor(color(R.color.expense_red));
        tvLeftLabel.setText(R.string.monthly_budget);
        tvUtilRight.setText(DateUtil.monthYear(month));

        if (budget > 0) {
            double remaining = budget - spent;
            int percentLeft = remaining > 0 ? Money.percent(remaining, budget) : 0;
            tvLeftValue.setText(Money.format(budget));
            tvRightLabel.setText(getString(R.string.remaining_percent_left, percentLeft));
            tvRightValue.setText(Money.format(remaining));
            tvRightValue.setTextColor(color(remaining >= 0 ? R.color.income_green : R.color.expense_red));
            tvUtilLeft.setText(getString(R.string.percent_utilized, Money.percent(spent, budget)));
            bindBudgetProgress(spent, budget);
        } else {
            tvLeftValue.setText(R.string.not_set);
            tvRightLabel.setText(R.string.label_remaining);
            tvRightValue.setText(R.string.not_set);
            tvRightValue.setTextColor(color(R.color.text_secondary));
            tvUtilLeft.setText(R.string.no_budget_this_month);
            UiUtil.setProgress(pbSummary, 0, color(R.color.income_green));
        }
    }
}
