package com.pennytrack.app.ui.dialogs;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pennytrack.app.R;
import com.pennytrack.app.data.FinanceRepository;
import com.pennytrack.app.data.model.Category;
import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.ui.adapters.IconPickerAdapter;
import com.pennytrack.app.util.DateUtil;
import com.pennytrack.app.util.Money;

import java.time.YearMonth;

public final class CategoryDialog {

    public interface Callback {
        void onCreated(Category category);

        void onCancelled();
    }

    private CategoryDialog() {
    }

    public static void show(Context context, String type, YearMonth budgetMonth, Callback callback) {
        FinanceRepository repository = FinanceRepository.get(context);
        boolean debit = Transaction.DEBIT.equals(type);

        View view = LayoutInflater.from(context).inflate(R.layout.dialog_category, null);
        TextView tvTitle = view.findViewById(R.id.tvCategoryTitle);
        EditText etName = view.findViewById(R.id.etCategoryName);
        EditText etBudget = view.findViewById(R.id.etCategoryBudget);
        TextView tvBudgetHint = view.findViewById(R.id.tvCategoryBudgetHint);
        RecyclerView rvIcons = view.findViewById(R.id.rvIcons);

        tvTitle.setText(debit ? R.string.category_new_expense : R.string.category_new_income);
        if (debit) {
            tvBudgetHint.setText(context.getString(R.string.category_budget_hint_debit, DateUtil.monthYear(budgetMonth)));
        } else {
            tvBudgetHint.setText(R.string.category_budget_hint_credit);
        }

        IconPickerAdapter iconAdapter = new IconPickerAdapter();
        rvIcons.setLayoutManager(new GridLayoutManager(context, 6));
        rvIcons.setAdapter(iconAdapter);

        boolean[] created = {false};
        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(view)
                .setPositiveButton(R.string.action_create, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();

        dialog.setOnDismissListener(d -> {
            if (!created[0]) {
                callback.onCancelled();
            }
        });

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                etName.setError(context.getString(R.string.error_category_name));
                etName.requestFocus();
                return;
            }
            if (repository.categoryExists(type, name)) {
                etName.setError(context.getString(R.string.error_category_exists));
                etName.requestFocus();
                return;
            }
            double budget = 0;
            String budgetText = etBudget.getText().toString().trim();
            if (!budgetText.isEmpty()) {
                Double parsed = Money.parse(budgetText);
                if (parsed == null || parsed < 0) {
                    etBudget.setError(context.getString(R.string.error_budget_value));
                    etBudget.requestFocus();
                    return;
                }
                budget = parsed;
            }
            Category category = repository.addCategory(type, name, iconAdapter.getSelectedKey(), budget, budgetMonth);
            created[0] = true;
            dialog.dismiss();
            Toast.makeText(context, context.getString(R.string.category_created, category.name), Toast.LENGTH_SHORT).show();
            callback.onCreated(category);
        }));
        dialog.show();
    }
}
