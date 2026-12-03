package com.pennytrack.app.ui.transactions;

import android.app.DatePickerDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.pennytrack.app.R;
import com.pennytrack.app.data.DataChangeNotifier;
import com.pennytrack.app.data.FinanceRepository;
import com.pennytrack.app.data.model.Category;
import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.ui.adapters.TransactionAdapter;
import com.pennytrack.app.ui.dialogs.MonthYearPickerDialog;
import com.pennytrack.app.ui.dialogs.TransactionDetailDialog;
import com.pennytrack.app.ui.dialogs.TransactionFormDialog;
import com.pennytrack.app.util.DateUtil;
import com.pennytrack.app.util.Money;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public abstract class TransactionsFragment extends Fragment implements DataChangeNotifier.Listener {

    protected FinanceRepository repository;

    protected TextView tvSummaryLabel;
    protected TextView tvSummaryAmount;
    protected TextView tvLeftLabel;
    protected TextView tvLeftValue;
    protected TextView tvRightLabel;
    protected TextView tvRightValue;
    protected TextView tvUtilLeft;
    protected TextView tvUtilRight;
    protected LinearProgressIndicator pbSummary;

    private final TransactionFilter filter = new TransactionFilter();
    private List<Transaction> allTransactions = new ArrayList<>();
    private List<Category> categories = new ArrayList<>();
    private TransactionAdapter adapter;

    private EditText etSearch;
    private ImageButton btnClearSearch;
    private Chip chipAll;
    private Chip chipSort;
    private Chip chipCategory;
    private Chip chipMonth;
    private Chip chipDate;
    private TextView tvFilterSummary;
    private TextView tvEmpty;

    protected abstract String transactionType();

    protected abstract String requestKey();

    protected abstract int titleRes();

    protected abstract int subtitleRes();

    protected abstract int addLabelRes();

    protected abstract int searchHintRes();

    protected abstract int emptyRes();

    protected abstract void bindSummary(YearMonth month);

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getParentFragmentManager().setFragmentResultListener(requestKey(), this, (key, result) -> openAddForm());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_transactions, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = FinanceRepository.get(requireContext());

        TextView tvTitle = view.findViewById(R.id.tvTitle);
        TextView tvSubtitle = view.findViewById(R.id.tvSubtitle);
        tvTitle.setText(titleRes());
        tvSubtitle.setText(subtitleRes());

        tvSummaryLabel = view.findViewById(R.id.tvSummaryLabel);
        tvSummaryAmount = view.findViewById(R.id.tvSummaryAmount);
        tvLeftLabel = view.findViewById(R.id.tvLeftLabel);
        tvLeftValue = view.findViewById(R.id.tvLeftValue);
        tvRightLabel = view.findViewById(R.id.tvRightLabel);
        tvRightValue = view.findViewById(R.id.tvRightValue);
        tvUtilLeft = view.findViewById(R.id.tvUtilLeft);
        tvUtilRight = view.findViewById(R.id.tvUtilRight);
        pbSummary = view.findViewById(R.id.pbSummary);
        tvFilterSummary = view.findViewById(R.id.tvFilterSummary);
        tvEmpty = view.findViewById(R.id.tvEmpty);

        MaterialButton btnAdd = view.findViewById(R.id.btnAdd);
        btnAdd.setText(addLabelRes());
        btnAdd.setOnClickListener(v -> openAddForm());

        RecyclerView rvTransactions = view.findViewById(R.id.rvTransactions);
        rvTransactions.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new TransactionAdapter(false, transaction -> TransactionDetailDialog.show(requireContext(), transaction));
        rvTransactions.setAdapter(adapter);

        setupSearch(view);
        setupChips(view);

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

    protected int color(int colorRes) {
        return UiUtil.color(requireContext(), colorRes);
    }

    private void openAddForm() {
        if (isAdded()) {
            new TransactionFormDialog(requireContext(), transactionType(), null).show();
        }
    }

    private void setupSearch(View view) {
        etSearch = view.findViewById(R.id.etSearch);
        btnClearSearch = view.findViewById(R.id.btnClearSearch);
        etSearch.setHint(searchHintRes());
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                filter.query = s.toString();
                btnClearSearch.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                applyFilter();
            }
        });
        btnClearSearch.setOnClickListener(v -> etSearch.setText(""));
    }

    private void setupChips(View view) {
        chipAll = view.findViewById(R.id.chipAll);
        chipSort = view.findViewById(R.id.chipSort);
        chipCategory = view.findViewById(R.id.chipCategory);
        chipMonth = view.findViewById(R.id.chipMonth);
        chipDate = view.findViewById(R.id.chipDate);

        chipAll.setOnClickListener(v -> {
            filter.clearFilters();
            filter.sort = TransactionFilter.SORT_NEWEST;
            etSearch.setText("");
            applyFilter();
        });
        chipSort.setOnClickListener(v -> showSortPicker());
        chipCategory.setOnClickListener(v -> showCategoryPicker());
        chipMonth.setOnClickListener(v -> showMonthPicker());
        chipDate.setOnClickListener(v -> showDatePicker());

        chipSort.setOnCloseIconClickListener(v -> {
            filter.sort = TransactionFilter.SORT_NEWEST;
            applyFilter();
        });
        chipCategory.setOnCloseIconClickListener(v -> {
            filter.categoryId = null;
            filter.categoryName = null;
            applyFilter();
        });
        chipMonth.setOnCloseIconClickListener(v -> {
            filter.month = null;
            applyFilter();
        });
        chipDate.setOnCloseIconClickListener(v -> {
            filter.date = null;
            applyFilter();
        });
    }

    private void showSortPicker() {
        String[] options = getResources().getStringArray(R.array.sort_options);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.sort_by)
                .setSingleChoiceItems(options, filter.sort, (dialog, which) -> {
                    filter.sort = which;
                    dialog.dismiss();
                    applyFilter();
                })
                .show();
    }

    private void showCategoryPicker() {
        String[] items = new String[categories.size() + 1];
        items[0] = getString(R.string.all_categories);
        int checked = 0;
        for (int i = 0; i < categories.size(); i++) {
            items[i + 1] = categories.get(i).name;
            if (categories.get(i).id.equals(filter.categoryId)) {
                checked = i + 1;
            }
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.filter_by_category)
                .setSingleChoiceItems(items, checked, (dialog, which) -> {
                    if (which == 0) {
                        filter.categoryId = null;
                        filter.categoryName = null;
                    } else {
                        Category category = categories.get(which - 1);
                        filter.categoryId = category.id;
                        filter.categoryName = category.name;
                    }
                    dialog.dismiss();
                    applyFilter();
                })
                .show();
    }

    private void showMonthPicker() {
        List<YearMonth> months = TransactionFilter.monthsIn(allTransactions);
        String[] items = new String[months.size() + 2];
        items[0] = getString(R.string.all_months);
        int checked = 0;
        for (int i = 0; i < months.size(); i++) {
            items[i + 1] = DateUtil.monthYear(months.get(i));
            if (months.get(i).equals(filter.month)) {
                checked = i + 1;
            }
        }
        items[items.length - 1] = getString(R.string.choose_other_month);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.filter_by_month)
                .setSingleChoiceItems(items, checked, (dialog, which) -> {
                    dialog.dismiss();
                    if (which == 0) {
                        filter.month = null;
                        applyFilter();
                    } else if (which == items.length - 1) {
                        YearMonth initial = filter.month != null ? filter.month : YearMonth.now();
                        MonthYearPickerDialog.show(requireContext(), initial, picked -> {
                            filter.month = picked;
                            filter.date = null;
                            applyFilter();
                        });
                    } else {
                        filter.month = months.get(which - 1);
                        filter.date = null;
                        applyFilter();
                    }
                })
                .show();
    }

    private void showDatePicker() {
        LocalDate initial = filter.date != null ? DateUtil.toDate(filter.date) : LocalDate.now();
        new DatePickerDialog(requireContext(), (picker, year, month, day) -> {
            filter.date = LocalDate.of(year, month + 1, day).toEpochDay();
            filter.month = null;
            applyFilter();
        }, initial.getYear(), initial.getMonthValue() - 1, initial.getDayOfMonth()).show();
    }

    protected void refresh() {
        if (getView() == null || repository == null) {
            return;
        }
        allTransactions = repository.getTransactions(transactionType());
        categories = repository.getCategories(transactionType());
        if (filter.categoryId != null) {
            boolean stillExists = false;
            for (Category category : categories) {
                if (category.id.equals(filter.categoryId)) {
                    stillExists = true;
                    filter.categoryName = category.name;
                    break;
                }
            }
            if (!stillExists) {
                filter.categoryId = null;
                filter.categoryName = null;
            }
        }
        bindSummary(YearMonth.now());
        applyFilter();
    }

    private void applyFilter() {
        if (adapter == null || getView() == null) {
            return;
        }
        List<Transaction> result = filter.apply(allTransactions);
        adapter.submit(result, filter.groupsByDay());

        double total = 0;
        for (Transaction t : result) {
            total += t.amount;
        }
        if (filter.isActive()) {
            tvFilterSummary.setText(getString(R.string.filter_summary_filtered, result.size(),
                    allTransactions.size(), Money.format(total)));
        } else {
            tvFilterSummary.setText(getResources().getQuantityString(R.plurals.transactions_total,
                    result.size(), result.size(), Money.format(total)));
        }

        if (result.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            tvEmpty.setText(allTransactions.isEmpty() ? emptyRes() : R.string.no_matching_transactions);
        } else {
            tvEmpty.setVisibility(View.GONE);
        }
        updateChips();
    }

    private void updateChips() {
        String[] sortLabels = getResources().getStringArray(R.array.sort_chip_labels);
        styleChip(chipAll, !filter.hasFilters(), false);
        chipSort.setText(sortLabels[filter.sort]);
        styleChip(chipSort, filter.sort != TransactionFilter.SORT_NEWEST, true);

        chipCategory.setText(filter.categoryId == null ? getString(R.string.chip_category) : filter.categoryName);
        styleChip(chipCategory, filter.categoryId != null, true);

        chipMonth.setText(filter.month == null ? getString(R.string.chip_month) : DateUtil.monthYearShort(filter.month));
        styleChip(chipMonth, filter.month != null, true);

        chipDate.setText(filter.date == null ? getString(R.string.chip_date) : DateUtil.full(filter.date));
        styleChip(chipDate, filter.date != null, true);
    }

    private void styleChip(Chip chip, boolean active, boolean closable) {
        Context context = requireContext();
        int background = UiUtil.color(context, active ? R.color.income_green_bg : R.color.surface_high);
        int text = UiUtil.color(context, active ? R.color.income_green : R.color.text_primary);
        chip.setChipBackgroundColor(ColorStateList.valueOf(background));
        chip.setTextColor(text);
        chip.setCloseIconTint(ColorStateList.valueOf(text));
        chip.setCloseIconVisible(active && closable);
    }

    protected void bindBudgetProgress(double used, double limit) {
        int percent = Money.percent(used, limit);
        UiUtil.setProgress(pbSummary, percent, UiUtil.levelColor(requireContext(), UiUtil.levelFor(used, limit)));
    }
}
