package com.pennytrack.app.ui.dialogs;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pennytrack.app.R;
import com.pennytrack.app.data.FinanceRepository;
import com.pennytrack.app.data.model.Budget;
import com.pennytrack.app.data.model.Category;
import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.ui.adapters.CategorySpinnerAdapter;
import com.pennytrack.app.util.DateUtil;
import com.pennytrack.app.util.Money;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class BudgetFormDialog {

    private final Context context;
    private final Budget editing;
    private final YearMonth defaultMonth;
    private final FinanceRepository repository;

    private AlertDialog dialog;
    private Spinner spCategory;
    private Spinner spMonth;
    private Spinner spYear;
    private EditText etAmount;
    private TextView tvInfo;
    private TextView tvCategoryError;
    private CategorySpinnerAdapter categoryAdapter;
    private final List<Integer> years = new ArrayList<>();
    private boolean hasCategories;

    public BudgetFormDialog(Context context, Budget editing, YearMonth defaultMonth) {
        this.context = context;
        this.editing = editing;
        this.defaultMonth = defaultMonth;
        this.repository = FinanceRepository.get(context);
    }

    public void show() {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_budget_form, null);
        TextView tvTitle = view.findViewById(R.id.tvBudgetFormTitle);
        spCategory = view.findViewById(R.id.spBudgetCategory);
        spMonth = view.findViewById(R.id.spMonth);
        spYear = view.findViewById(R.id.spYear);
        etAmount = view.findViewById(R.id.etBudgetAmount);
        tvInfo = view.findViewById(R.id.tvBudgetInfo);
        tvCategoryError = view.findViewById(R.id.tvBudgetCategoryError);

        tvTitle.setText(editing == null ? R.string.budget_form_new : R.string.budget_form_edit);

        List<Category> categories = repository.getCategories(Transaction.DEBIT);
        hasCategories = !categories.isEmpty();
        categoryAdapter = new CategorySpinnerAdapter(context, context.getString(R.string.select_category), false);
        categoryAdapter.setCategories(categories);
        spCategory.setAdapter(categoryAdapter);

        ArrayAdapter<String> monthAdapter = new ArrayAdapter<>(context, R.layout.item_spinner_text, DateUtil.monthNames());
        monthAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown_text);
        spMonth.setAdapter(monthAdapter);

        YearMonth initial = editing != null ? editing.yearMonth() : defaultMonth;
        int currentYear = YearMonth.now().getYear();
        int firstYear = Math.min(currentYear - 5, initial.getYear());
        int lastYear = Math.max(currentYear + 5, initial.getYear());
        List<String> yearLabels = new ArrayList<>();
        for (int y = firstYear; y <= lastYear; y++) {
            years.add(y);
            yearLabels.add(String.valueOf(y));
        }
        ArrayAdapter<String> yearAdapter = new ArrayAdapter<>(context, R.layout.item_spinner_text, yearLabels);
        yearAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown_text);
        spYear.setAdapter(yearAdapter);

        spMonth.setSelection(initial.getMonthValue() - 1);
        spYear.setSelection(years.indexOf(initial.getYear()));

        if (editing != null) {
            spCategory.setSelection(categoryAdapter.positionOf(editing.categoryId));
            etAmount.setText(Money.forInput(editing.amount));
        }

        spCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                Category category = categoryAdapter.getCategory(position);
                if (category != null) {
                    tvCategoryError.setVisibility(View.GONE);
                    if (etAmount.getText().toString().trim().isEmpty() && category.budget > 0) {
                        etAmount.setText(Money.forInput(category.budget));
                    }
                }
                updateInfo();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        AdapterView.OnItemSelectedListener periodListener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                updateInfo();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        spMonth.setOnItemSelectedListener(periodListener);
        spYear.setOnItemSelectedListener(periodListener);

        dialog = new MaterialAlertDialogBuilder(context)
                .setView(view)
                .setPositiveButton(editing == null ? R.string.action_save : R.string.action_update, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> attemptSave()));
        dialog.show();
        updateInfo();
    }

    private YearMonth selectedMonth() {
        int yearIndex = Math.max(0, spYear.getSelectedItemPosition());
        return YearMonth.of(years.get(yearIndex), spMonth.getSelectedItemPosition() + 1);
    }

    private void updateInfo() {
        if (!hasCategories) {
            tvInfo.setText(R.string.budget_form_no_categories);
            return;
        }
        Category category = categoryAdapter.getCategory(spCategory.getSelectedItemPosition());
        if (category == null) {
            tvInfo.setText(R.string.budget_form_hint);
            return;
        }
        YearMonth month = selectedMonth();
        double spent = repository.spentInCategory(category.id, month, null);
        String text = context.getString(R.string.budget_form_spent, DateUtil.monthYear(month), Money.format(spent));
        Budget existing = repository.getBudget(category.id, month);
        if (existing != null && (editing == null || !existing.id.equals(editing.id))) {
            text = text + "\n" + context.getString(R.string.budget_form_exists, Money.format(existing.amount));
        }
        tvInfo.setText(text);
    }

    private void attemptSave() {
        Category category = categoryAdapter.getCategory(spCategory.getSelectedItemPosition());
        if (category == null) {
            tvCategoryError.setVisibility(View.VISIBLE);
            return;
        }
        Double amount = Money.parse(etAmount.getText().toString());
        if (amount == null || amount <= 0) {
            etAmount.setError(context.getString(R.string.error_amount));
            etAmount.requestFocus();
            return;
        }
        YearMonth month = selectedMonth();
        Budget existing = repository.getBudget(category.id, month);
        if (existing != null && (editing == null || !existing.id.equals(editing.id))) {
            showDuplicateDialog(category, existing, month);
            return;
        }

        Budget budget = new Budget();
        budget.categoryId = category.id;
        budget.month = month.getMonthValue();
        budget.year = month.getYear();
        budget.amount = Math.round(amount * 100.0) / 100.0;
        repository.saveBudget(budget, editing);
        Toast.makeText(context, editing == null ? R.string.budget_saved : R.string.budget_updated, Toast.LENGTH_SHORT).show();
        dialog.dismiss();
    }

    private void showDuplicateDialog(Category category, Budget existing, YearMonth month) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.budget_duplicate_title)
                .setMessage(context.getString(R.string.budget_duplicate_message, category.name,
                        Money.format(existing.amount), DateUtil.monthYear(month)))
                .setPositiveButton(R.string.budget_edit_existing, (d, which) -> {
                    dialog.dismiss();
                    new BudgetFormDialog(context, existing, month).show();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
