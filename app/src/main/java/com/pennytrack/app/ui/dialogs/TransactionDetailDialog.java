package com.pennytrack.app.ui.dialogs;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pennytrack.app.R;
import com.pennytrack.app.data.FinanceRepository;
import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.util.DateUtil;
import com.pennytrack.app.util.IconCatalog;
import com.pennytrack.app.util.Money;

public final class TransactionDetailDialog {

    private TransactionDetailDialog() {
    }

    public static void show(Context context, Transaction transaction) {
        boolean credit = transaction.isCredit();
        int accent = UiUtil.color(context, credit ? R.color.income_green : R.color.expense_red);
        int accentBg = UiUtil.color(context, credit ? R.color.income_green_bg : R.color.expense_red_bg);

        View view = LayoutInflater.from(context).inflate(R.layout.dialog_transaction_detail, null);
        View iconBox = view.findViewById(R.id.detailIconBox);
        ImageView ivIcon = view.findViewById(R.id.ivDetailIcon);
        TextView tvTitle = view.findViewById(R.id.tvDetailTitle);
        TextView tvAmount = view.findViewById(R.id.tvDetailAmount);
        TextView tvType = view.findViewById(R.id.tvDetailType);
        LinearLayout rows = view.findViewById(R.id.detailRows);

        ivIcon.setImageResource(IconCatalog.resFor(transaction.categoryIcon));
        UiUtil.tint(ivIcon, accent);
        UiUtil.tintBackground(iconBox, accentBg);
        tvTitle.setText(transaction.title());
        tvAmount.setText(Money.signed(transaction.amount, credit));
        tvAmount.setTextColor(accent);
        tvType.setText(credit ? R.string.type_credit_long : R.string.type_debit_long);
        tvType.setTextColor(accent);
        UiUtil.tintBackground(tvType, accentBg);

        String description = transaction.description == null || transaction.description.trim().isEmpty()
                ? context.getString(R.string.no_description) : transaction.description;
        UiUtil.addRow(rows, context.getString(R.string.label_description), description, null);
        UiUtil.addRow(rows, context.getString(R.string.label_category), transaction.displayCategory(), null);
        UiUtil.addRow(rows, context.getString(R.string.label_account),
                transaction.accountName == null ? "-" : transaction.accountName, null);
        UiUtil.addRow(rows, context.getString(R.string.label_date), DateUtil.full(transaction.date), null);

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(view)
                .setPositiveButton(R.string.action_edit, (d, which) ->
                        new TransactionFormDialog(context, transaction.type, transaction).show())
                .setNeutralButton(R.string.action_delete, (d, which) -> confirmDelete(context, transaction))
                .setNegativeButton(R.string.action_close, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(UiUtil.color(context, R.color.expense_red));
    }

    private static void confirmDelete(Context context, Transaction transaction) {
        String message = context.getString(R.string.delete_transaction_message,
                Money.format(transaction.amount), transaction.displayCategory(), DateUtil.full(transaction.date));
        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(transaction.isCredit() ? R.string.delete_income_title : R.string.delete_expense_title)
                .setMessage(message)
                .setPositiveButton(R.string.action_delete, (d, which) -> {
                    FinanceRepository.get(context).deleteTransaction(transaction);
                    Toast.makeText(context, R.string.transaction_deleted, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(UiUtil.color(context, R.color.expense_red));
    }
}
