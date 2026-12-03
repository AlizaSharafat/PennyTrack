package com.pennytrack.app.ui.dialogs;

import android.app.DatePickerDialog;
import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.pennytrack.app.R;
import com.pennytrack.app.data.FinanceRepository;
import com.pennytrack.app.data.model.Budget;
import com.pennytrack.app.data.model.Category;
import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.ui.adapters.CategorySpinnerAdapter;
import com.pennytrack.app.util.DateUtil;
import com.pennytrack.app.util.Money;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public class TransactionFormDialog {

    private final Context context;
    private final String type;
    private final Transaction editing;
    private final FinanceRepository repository;

    private AlertDialog dialog;
    private EditText etAmount;
    private EditText etNote;
    private Spinner spAccount;
    private Spinner spCategory;
    private TextView tvDate;
    private TextView tvCategoryError;
    private View budgetBox;
    private TextView tvBudgetTitle;
    private TextView tvBudgetValue;
    private TextView tvBudgetUsed;
    private TextView tvBudgetRemaining;
    private TextView tvBudgetAfter;
    private LinearProgressIndicator pbBudget;

    private CategorySpinnerAdapter categoryAdapter;
    private List<String> accounts;
    private long selectedDate;
    private int lastCategoryPosition = CategorySpinnerAdapter.POSITION_PLACEHOLDER;

    public TransactionFormDialog(Context context, String type, Transaction editing) {
        this.context = context;
        this.type = type;
        this.editing = editing;
        this.repository = FinanceRepository.get(context);
    }

    private boolean isDebit() {
        return Transaction.DEBIT.equals(type);
    }

    public void show() {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_transaction_form, null);
        TextView tvTitle = view.findViewById(R.id.tvFormTitle);
        etAmount = view.findViewById(R.id.etAmount);
        etNote = view.findViewById(R.id.etNote);
        spAccount = view.findViewById(R.id.spAccount);
        spCategory = view.findViewById(R.id.spCategory);
        tvDate = view.findViewById(R.id.tvDate);
        tvCategoryError = view.findViewById(R.id.tvCategoryError);
        budgetBox = view.findViewById(R.id.budgetBox);
        tvBudgetTitle = view.findViewById(R.id.tvBudgetTitle);
        tvBudgetValue = view.findViewById(R.id.tvBudgetValue);
        tvBudgetUsed = view.findViewById(R.id.tvBudgetUsed);
        tvBudgetRemaining = view.findViewById(R.id.tvBudgetRemaining);
        tvBudgetAfter = view.findViewById(R.id.tvBudgetAfter);
        pbBudget = view.findViewById(R.id.pbBudget);
        MaterialButton btnCancel = view.findViewById(R.id.btnCancel);
        MaterialButton btnSave = view.findViewById(R.id.btnSave);

        if (editing == null) {
            tvTitle.setText(isDebit() ? R.string.form_new_expense : R.string.form_new_income);
        } else {
            tvTitle.setText(isDebit() ? R.string.form_edit_expense : R.string.form_edit_income);
        }
        btnSave.setText(isDebit() ? R.string.form_save_expense : R.string.form_save_income);

        setupAccounts();
        setupCategories();
        setupDate(view);

        if (editing != null) {
            etAmount.setText(Money.forInput(editing.amount));
            etNote.setText(editing.description);
        }
        etAmount.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                updateBudgetBox();
            }
        });

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> attemptSave());

        dialog = new MaterialAlertDialogBuilder(context).setView(view).create();
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        dialog.show();
        updateBudgetBox();
    }

    private void setupAccounts() {
        accounts = repository.accountNames();
        if (editing != null && editing.accountName != null && !accounts.contains(editing.accountName)) {
            accounts.add(0, editing.accountName);
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(context, R.layout.item_spinner_text, accounts);
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown_text);
        spAccount.setAdapter(adapter);
        if (editing != null && editing.accountName != null) {
            spAccount.setSelection(Math.max(0, accounts.indexOf(editing.accountName)));
        }
    }

    private void setupCategories() {
        categoryAdapter = new CategorySpinnerAdapter(context, context.getString(R.string.select_category), true);
        categoryAdapter.setCategories(repository.getCategories(type));
        spCategory.setAdapter(categoryAdapter);
        if (editing != null) {
            int position = categoryAdapter.positionOf(editing.categoryId);
            if (position != CategorySpinnerAdapter.POSITION_PLACEHOLDER) {
                spCategory.setSelection(position);
                lastCategoryPosition = position;
            }
        }
        spCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (categoryAdapter.isCreateRow(position)) {
                    openCreateCategory();
                    return;
                }
                lastCategoryPosition = position;
                if (categoryAdapter.getCategory(position) != null) {
                    tvCategoryError.setVisibility(View.GONE);
                }
                updateBudgetBox();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void openCreateCategory() {
        CategoryDialog.show(context, type, DateUtil.monthOf(selectedDate), new CategoryDialog.Callback() {
            @Override
            public void onCreated(Category category) {
                categoryAdapter.setCategories(repository.getCategories(type));
                int position = categoryAdapter.positionOf(category.id);
                lastCategoryPosition = position;
                spCategory.setSelection(position);
                tvCategoryError.setVisibility(View.GONE);
                updateBudgetBox();
            }

            @Override
            public void onCancelled() {
                spCategory.setSelection(lastCategoryPosition);
            }
        });
    }

    private void setupDate(View view) {
        selectedDate = editing != null ? editing.date : DateUtil.today();
        showDate();
        view.findViewById(R.id.rowDate).setOnClickListener(v -> {
            LocalDate current = DateUtil.toDate(selectedDate);
            DatePickerDialog picker = new DatePickerDialog(context, (datePicker, year, month, day) -> {
                selectedDate = LocalDate.of(year, month + 1, day).toEpochDay();
                showDate();
                updateBudgetBox();
            }, current.getYear(), current.getMonthValue() - 1, current.getDayOfMonth());
            picker.show();
        });
    }

    private void showDate() {
        String friendly = DateUtil.friendly(selectedDate);
        String full = DateUtil.full(selectedDate);
        boolean relative = "Today".equals(friendly) || "Yesterday".equals(friendly);
        tvDate.setText(relative ? friendly + ", " + full : full);
    }

    private Category selectedCategory() {
        return categoryAdapter.getCategory(spCategory.getSelectedItemPosition());
    }

    private void updateBudgetBox() {
        if (budgetBox == null) {
            return;
        }
        Category category = isDebit() ? selectedCategory() : null;
        if (category == null) {
            budgetBox.setVisibility(View.GONE);
            return;
        }
        budgetBox.setVisibility(View.VISIBLE);
        YearMonth month = DateUtil.monthOf(selectedDate);
        tvBudgetTitle.setText(context.getString(R.string.form_budget_title, category.name, DateUtil.monthYearShort(month)));

        Budget budget = repository.getBudget(category.id, month);
        double spent = repository.spentInCategory(category.id, month, editing == null ? null : editing.id);

        if (budget == null || budget.amount <= 0) {
            tvBudgetValue.setText(R.string.not_set);
            pbBudget.setVisibility(View.GONE);
            tvBudgetUsed.setText(context.getString(R.string.form_spent_so_far, Money.format(spent)));
            tvBudgetRemaining.setText("");
            tvBudgetAfter.setVisibility(View.GONE);
            return;
        }

        int percent = Money.percent(spent, budget.amount);
        int levelColor = UiUtil.levelColor(context, UiUtil.levelFor(spent, budget.amount));
        pbBudget.setVisibility(View.VISIBLE);
        UiUtil.setProgress(pbBudget, percent, levelColor);
        tvBudgetValue.setText(context.getString(R.string.form_budget_value, Money.format(spent), Money.plain(budget.amount)));
        tvBudgetUsed.setText(context.getString(R.string.percent_utilized, percent));

        double remaining = budget.amount - spent;
        if (remaining >= 0) {
            tvBudgetRemaining.setText(context.getString(R.string.amount_remaining, Money.format(remaining)));
            tvBudgetRemaining.setTextColor(UiUtil.color(context, R.color.income_green));
        } else {
            tvBudgetRemaining.setText(context.getString(R.string.amount_over, Money.format(-remaining)));
            tvBudgetRemaining.setTextColor(UiUtil.color(context, R.color.expense_red));
        }

        Double amount = Money.parse(etAmount.getText().toString());
        if (amount != null && amount > 0) {
            double after = spent + amount;
            tvBudgetAfter.setVisibility(View.VISIBLE);
            tvBudgetAfter.setText(context.getString(R.string.form_after_expense, Money.format(after),
                    Money.percent(after, budget.amount)));
            tvBudgetAfter.setTextColor(UiUtil.color(context,
                    after > budget.amount ? R.color.expense_red : R.color.text_secondary));
        } else {
            tvBudgetAfter.setVisibility(View.GONE);
        }
    }

    private void attemptSave() {
        Double amount = Money.parse(etAmount.getText().toString());
        if (amount == null || amount <= 0) {
            etAmount.setError(context.getString(R.string.error_amount));
            etAmount.requestFocus();
            return;
        }
        Category category = selectedCategory();
        if (category == null) {
            tvCategoryError.setVisibility(View.VISIBLE);
            return;
        }

        Transaction transaction = editing != null ? editing.copy() : new Transaction();
        transaction.type = type;
        transaction.amount = Math.round(amount * 100.0) / 100.0;
        transaction.categoryId = category.id;
        transaction.categoryName = category.name;
        transaction.categoryIcon = category.icon;
        Object account = spAccount.getSelectedItem();
        transaction.accountName = account == null ? null : account.toString();
        String note = etNote.getText().toString().trim();
        transaction.description = note.isEmpty() ? null : note;
        transaction.date = selectedDate;

        if (isDebit()) {
            YearMonth month = DateUtil.monthOf(transaction.date);
            Budget budget = repository.getBudget(category.id, month);
            if (budget != null && budget.amount > 0) {
                double previous = repository.spentInCategory(category.id, month, editing == null ? null : editing.id);
                double resulting = previous + transaction.amount;
                if (resulting > budget.amount) {
                    showBudgetWarning(transaction, category, budget, previous, resulting);
                    return;
                }
            }
        }
        commit(transaction);
    }

    private void showBudgetWarning(Transaction transaction, Category category, Budget budget,
                                   double previous, double resulting) {
        BudgetWarningDialog.show(context, category, budget, previous, transaction.amount, resulting,
                new BudgetWarningDialog.Listener() {
                    @Override
                    public void onChangeBudget(double newBudget) {
                        Budget updated = new Budget();
                        updated.categoryId = budget.categoryId;
                        updated.month = budget.month;
                        updated.year = budget.year;
                        updated.amount = newBudget;
                        updated.createdAt = budget.createdAt;
                        repository.saveBudget(updated, budget);
                        Toast.makeText(context, context.getString(R.string.budget_updated_to,
                                category.name, Money.format(newBudget)), Toast.LENGTH_SHORT).show();
                        commit(transaction);
                    }

                    @Override
                    public void onProceed() {
                        commit(transaction);
                    }

                    @Override
                    public void onCancel() {
                        dialog.dismiss();
                        Toast.makeText(context, R.string.transaction_discarded, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void commit(Transaction transaction) {
        boolean isNew = editing == null;
        repository.saveTransaction(transaction);
        int message;
        if (isDebit()) {
            message = isNew ? R.string.expense_saved : R.string.expense_updated;
        } else {
            message = isNew ? R.string.income_saved : R.string.income_updated;
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
        dialog.dismiss();
    }
}
