package com.pennytrack.app.ui.transactions;

import com.pennytrack.app.R;
import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.util.DateUtil;
import com.pennytrack.app.util.Money;

import java.time.YearMonth;

public class CreditFragment extends TransactionsFragment {

    public static final String REQUEST_ADD = "request_add_credit";

    @Override
    protected String transactionType() {
        return Transaction.CREDIT;
    }

    @Override
    protected String requestKey() {
        return REQUEST_ADD;
    }

    @Override
    protected int titleRes() {
        return R.string.credit_title;
    }

    @Override
    protected int subtitleRes() {
        return R.string.credit_subtitle;
    }

    @Override
    protected int addLabelRes() {
        return R.string.credit_add;
    }

    @Override
    protected int searchHintRes() {
        return R.string.credit_search_hint;
    }

    @Override
    protected int emptyRes() {
        return R.string.credit_empty;
    }

    @Override
    protected void bindSummary(YearMonth month) {
        double income = repository.sum(Transaction.CREDIT, month);
        double spent = repository.sum(Transaction.DEBIT, month);
        double remaining = income - spent;

        tvSummaryLabel.setText(R.string.credit_summary_label);
        tvSummaryAmount.setText(Money.format(income));
        tvSummaryAmount.setTextColor(color(R.color.income_green));
        tvLeftLabel.setText(R.string.credit_spent_this_month);
        tvLeftValue.setText(Money.format(spent));
        tvUtilRight.setText(DateUtil.monthYear(month));

        if (income > 0) {
            int percentLeft = remaining > 0 ? Money.percent(remaining, income) : 0;
            tvRightLabel.setText(getString(R.string.remaining_percent_left, percentLeft));
            tvUtilLeft.setText(getString(R.string.credit_income_used, Money.percent(spent, income)));
            bindBudgetProgress(spent, income);
        } else {
            tvRightLabel.setText(R.string.label_remaining);
            tvUtilLeft.setText(R.string.credit_no_income);
            UiUtil.setProgress(pbSummary, 0, color(R.color.income_green));
        }
        tvRightValue.setText(Money.format(remaining));
        tvRightValue.setTextColor(color(remaining >= 0 ? R.color.income_green : R.color.expense_red));
    }
}
