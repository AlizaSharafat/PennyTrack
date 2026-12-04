package com.pennytrack.app.ui.budget;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.pennytrack.app.R;
import com.pennytrack.app.data.DataChangeNotifier;
import com.pennytrack.app.data.FinanceRepository;
import com.pennytrack.app.data.model.Budget;
import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.ui.adapters.BudgetAdapter;
import com.pennytrack.app.ui.dialogs.BudgetFormDialog;
import com.pennytrack.app.ui.dialogs.MonthYearPickerDialog;
import com.pennytrack.app.util.DateUtil;
import com.pennytrack.app.util.Money;

import java.time.YearMonth;
import java.util.List;

public class BudgetFragment extends Fragment implements DataChangeNotifier.Listener {

    private FinanceRepository repository;
    private BudgetAdapter adapter;
    private YearMonth month = YearMonth.now();

    private TextView tvMonth;
    private TextView tvAllocated;
    private TextView tvTotalSpent;
    private TextView tvRemaining;
    private TextView tvOverallPercent;
    private TextView tvCategoryCount;
    private TextView tvEmpty;
    private TextView tvWarning;
    private ImageView ivWarning;
    private View warningBanner;
    private LinearProgressIndicator pbOverall;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_budget, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = FinanceRepository.get(requireContext());

        tvMonth = view.findViewById(R.id.tvMonth);
        tvAllocated = view.findViewById(R.id.tvAllocated);
        tvTotalSpent = view.findViewById(R.id.tvTotalSpent);
        tvRemaining = view.findViewById(R.id.tvBudgetRemaining);
        tvOverallPercent = view.findViewById(R.id.tvOverallPercent);
        tvCategoryCount = view.findViewById(R.id.tvCategoryCount);
        tvEmpty = view.findViewById(R.id.tvBudgetEmpty);
        tvWarning = view.findViewById(R.id.tvBudgetWarning);
        ivWarning = view.findViewById(R.id.ivWarning);
        warningBanner = view.findViewById(R.id.warningBanner);
        pbOverall = view.findViewById(R.id.pbOverall);

        view.findViewById(R.id.btnPrevMonth).setOnClickListener(v -> {
            month = month.minusMonths(1);
            refresh();
        });
        view.findViewById(R.id.btnNextMonth).setOnClickListener(v -> {
            month = month.plusMonths(1);
            refresh();
        });
        view.findViewById(R.id.monthLabel).setOnClickListener(v ->
                MonthYearPickerDialog.show(requireContext(), month, picked -> {
                    month = picked;
                    refresh();
                }));
        view.findViewById(R.id.btnAddBudget).setOnClickListener(v ->
                new BudgetFormDialog(requireContext(), null, month).show());

        RecyclerView rvBudgets = view.findViewById(R.id.rvBudgets);
        rvBudgets.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new BudgetAdapter(this::showBudgetOptions);
        rvBudgets.setAdapter(adapter);

        DataChangeNotifier.register(this);
        refresh();
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    public void onDestroyView() {
        DataChangeNotifier.unregister(this);
        super.onDestroyView();
    }

    @Override
    public void onDataChanged() {
        refresh();
    }

    private void refresh() {
        Context context = getContext();
        if (context == null || getView() == null) {
            return;
        }
        tvMonth.setText(DateUtil.monthYear(month));

        List<Budget> budgets = repository.getBudgets(month);
        double allocated = 0;
        int near = 0;
        int over = 0;
        for (Budget budget : budgets) {
            allocated += budget.amount;
            if (budget.level() == Budget.LEVEL_OVER) {
                over++;
            } else if (budget.level() == Budget.LEVEL_NEAR) {
                near++;
            }
        }
        double spent = repository.sum(Transaction.DEBIT, month);
        double remaining = allocated - spent;
        int percent = Money.percent(spent, allocated);

        tvAllocated.setText(Money.format(allocated));
        tvTotalSpent.setText(Money.format(spent));
        tvRemaining.setText(Money.format(remaining));
        tvRemaining.setTextColor(UiUtil.color(context, remaining >= 0 ? R.color.income_green : R.color.expense_red));

        int overallColor = allocated > 0
                ? UiUtil.levelColor(context, UiUtil.levelFor(spent, allocated))
                : UiUtil.color(context, R.color.income_green);
        tvOverallPercent.setText(getString(R.string.percent_value, percent));
        tvOverallPercent.setTextColor(overallColor);
        UiUtil.setProgress(pbOverall, percent, overallColor);

        tvCategoryCount.setText(getResources().getQuantityString(R.plurals.category_count, budgets.size(), budgets.size()));
        adapter.submit(budgets);

        if (budgets.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            tvEmpty.setText(getString(R.string.budget_empty, DateUtil.monthYear(month)));
        } else {
            tvEmpty.setVisibility(View.GONE);
        }

        if (over > 0 || near > 0) {
            warningBanner.setVisibility(View.VISIBLE);
            int warningColor = UiUtil.color(context, over > 0 ? R.color.expense_red : R.color.warning_amber);
            UiUtil.tint(ivWarning, warningColor);
            if (over > 0 && near > 0) {
                tvWarning.setText(getString(R.string.budget_warning_both, over, near));
            } else if (over > 0) {
                tvWarning.setText(getResources().getQuantityString(R.plurals.budget_warning_over, over, over));
            } else {
                tvWarning.setText(getResources().getQuantityString(R.plurals.budget_warning_near, near, near));
            }
        } else {
            warningBanner.setVisibility(View.GONE);
        }
    }

    private void showBudgetOptions(Budget budget) {
        String[] options = {getString(R.string.budget_option_edit), getString(R.string.budget_option_delete)};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.budget_options_title, budget.displayName(), DateUtil.monthYear(budget.yearMonth())))
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        new BudgetFormDialog(requireContext(), budget, budget.yearMonth()).show();
                    } else {
                        confirmDelete(budget);
                    }
                })
                .show();
    }

    private void confirmDelete(Budget budget) {
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.budget_delete_title)
                .setMessage(getString(R.string.budget_delete_message, Money.format(budget.amount),
                        budget.displayName(), DateUtil.monthYear(budget.yearMonth())))
                .setPositiveButton(R.string.action_delete, (d, which) -> {
                    repository.deleteBudget(budget);
                    Toast.makeText(requireContext(), R.string.budget_deleted, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(UiUtil.color(requireContext(), R.color.expense_red));
    }
}
