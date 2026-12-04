package com.pennytrack.app.ui.reports;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.BarLineChartBase;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.pennytrack.app.R;
import com.pennytrack.app.data.DataChangeNotifier;
import com.pennytrack.app.data.FinanceRepository;
import com.pennytrack.app.data.model.Budget;
import com.pennytrack.app.data.model.CategoryTotal;
import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.ui.dialogs.MonthYearPickerDialog;
import com.pennytrack.app.util.DateUtil;
import com.pennytrack.app.util.Money;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class ReportsFragment extends Fragment implements DataChangeNotifier.Listener {

    private static final int TREND_MONTHS = 6;
    private static final int[] PALETTE = {
            R.color.chart_1, R.color.chart_2, R.color.chart_3, R.color.chart_4,
            R.color.chart_5, R.color.chart_6, R.color.chart_7, R.color.chart_8
    };

    private FinanceRepository repository;
    private YearMonth month = YearMonth.now();

    private TextView tvMonth;
    private TextView tvNetSavings;
    private TextView tvSavedTag;
    private TextView tvReportIncome;
    private TextView tvReportExpense;
    private TextView tvIncomeExpensePeriod;
    private TextView tvIncomeExpenseEmpty;
    private TextView tvDistributionEmpty;
    private TextView tvTrendEmpty;
    private TextView tvBudgetChartEmpty;
    private LinearLayout legendContainer;
    private BarChart chartIncomeExpense;
    private PieChart chartDistribution;
    private LineChart chartTrend;
    private BarChart chartBudget;

    private final ValueFormatter compactFormatter = new ValueFormatter() {
        @Override
        public String getFormattedValue(float value) {
            return Money.compact(value);
        }
    };

    private final ValueFormatter moneyFormatter = new ValueFormatter() {
        @Override
        public String getFormattedValue(float value) {
            return "Rs. " + Money.compact(value);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_reports, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = FinanceRepository.get(requireContext());

        tvMonth = view.findViewById(R.id.tvMonth);
        tvNetSavings = view.findViewById(R.id.tvNetSavings);
        tvSavedTag = view.findViewById(R.id.tvSavedTag);
        tvReportIncome = view.findViewById(R.id.tvReportIncome);
        tvReportExpense = view.findViewById(R.id.tvReportExpense);
        tvIncomeExpensePeriod = view.findViewById(R.id.tvIncomeExpensePeriod);
        tvIncomeExpenseEmpty = view.findViewById(R.id.tvIncomeExpenseEmpty);
        tvDistributionEmpty = view.findViewById(R.id.tvDistributionEmpty);
        tvTrendEmpty = view.findViewById(R.id.tvTrendEmpty);
        tvBudgetChartEmpty = view.findViewById(R.id.tvBudgetChartEmpty);
        legendContainer = view.findViewById(R.id.legendContainer);
        chartIncomeExpense = view.findViewById(R.id.chartIncomeExpense);
        chartDistribution = view.findViewById(R.id.chartDistribution);
        chartTrend = view.findViewById(R.id.chartTrend);
        chartBudget = view.findViewById(R.id.chartBudget);

        styleAxisChart(chartIncomeExpense);
        styleAxisChart(chartTrend);
        styleAxisChart(chartBudget);
        stylePieChart();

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

    private int color(int res) {
        return UiUtil.color(requireContext(), res);
    }

    private void styleAxisChart(BarLineChartBase<?> chart) {
        chart.getDescription().setEnabled(false);
        chart.getLegend().setEnabled(false);
        chart.setNoDataText(getString(R.string.reports_no_data));
        chart.setNoDataTextColor(color(R.color.text_secondary));
        chart.setDrawGridBackground(false);
        chart.setScaleEnabled(false);
        chart.setPinchZoom(false);
        chart.setDoubleTapToZoomEnabled(false);
        chart.setExtraBottomOffset(6f);
        chart.getAxisRight().setEnabled(false);

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
        xAxis.setTextColor(color(R.color.text_secondary));
        xAxis.setAxisLineColor(color(R.color.stroke));
        xAxis.setTextSize(11f);

        YAxis left = chart.getAxisLeft();
        left.setAxisMinimum(0f);
        left.setDrawAxisLine(false);
        left.setGridColor(color(R.color.track));
        left.setTextColor(color(R.color.text_secondary));
        left.setLabelCount(4, false);
        left.setValueFormatter(compactFormatter);
    }

    private void stylePieChart() {
        chartDistribution.getDescription().setEnabled(false);
        chartDistribution.getLegend().setEnabled(false);
        chartDistribution.setNoDataText(getString(R.string.reports_no_data));
        chartDistribution.setNoDataTextColor(color(R.color.text_secondary));
        chartDistribution.setDrawHoleEnabled(true);
        chartDistribution.setHoleColor(Color.TRANSPARENT);
        chartDistribution.setHoleRadius(70f);
        chartDistribution.setTransparentCircleRadius(0f);
        chartDistribution.setDrawEntryLabels(false);
        chartDistribution.setUsePercentValues(false);
        chartDistribution.setRotationEnabled(false);
        chartDistribution.setCenterTextColor(color(R.color.text_primary));
        chartDistribution.setCenterTextSize(15f);
    }

    private static ValueFormatter labelFormatter(String[] labels, boolean centered) {
        return new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = centered ? (int) Math.floor(value) : Math.round(value);
                return index >= 0 && index < labels.length ? labels[index] : "";
            }
        };
    }

    private void refresh() {
        Context context = getContext();
        if (context == null || getView() == null) {
            return;
        }
        tvMonth.setText(DateUtil.monthYear(month));
        tvIncomeExpensePeriod.setText(DateUtil.monthYearShort(month));

        double income = repository.sum(Transaction.CREDIT, month);
        double expense = repository.sum(Transaction.DEBIT, month);
        double net = income - expense;

        tvNetSavings.setText(Money.format(net));
        tvNetSavings.setTextColor(color(net >= 0 ? R.color.text_primary : R.color.expense_red));
        tvReportIncome.setText(Money.format(income));
        tvReportExpense.setText(Money.format(expense));

        if (income > 0) {
            tvSavedTag.setVisibility(View.VISIBLE);
            if (net >= 0) {
                tvSavedTag.setText(getString(R.string.reports_saved_percent, Money.percent(net, income)));
                tvSavedTag.setTextColor(color(R.color.income_green));
                UiUtil.tintBackground(tvSavedTag, color(R.color.income_green_bg));
            } else {
                tvSavedTag.setText(R.string.reports_overspent);
                tvSavedTag.setTextColor(color(R.color.expense_red));
                UiUtil.tintBackground(tvSavedTag, color(R.color.expense_red_bg));
            }
        } else if (expense > 0) {
            tvSavedTag.setVisibility(View.VISIBLE);
            tvSavedTag.setText(R.string.reports_no_income_tag);
            tvSavedTag.setTextColor(color(R.color.warning_amber));
            UiUtil.tintBackground(tvSavedTag, color(R.color.warning_amber_bg));
        } else {
            tvSavedTag.setVisibility(View.GONE);
        }

        renderIncomeVsExpenses(income, expense);
        renderDistribution();
        renderTrend();
        renderBudgetVsActual();
    }

    private void renderIncomeVsExpenses(double income, double expense) {
        if (income <= 0 && expense <= 0) {
            chartIncomeExpense.clear();
            chartIncomeExpense.setVisibility(View.GONE);
            tvIncomeExpenseEmpty.setVisibility(View.VISIBLE);
            return;
        }
        chartIncomeExpense.setVisibility(View.VISIBLE);
        tvIncomeExpenseEmpty.setVisibility(View.GONE);

        List<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0f, (float) income));
        entries.add(new BarEntry(1f, (float) expense));
        BarDataSet dataSet = new BarDataSet(entries, getString(R.string.reports_income_vs_expenses));
        dataSet.setColors(color(R.color.income_green), color(R.color.expense_red));
        dataSet.setValueTextColor(color(R.color.text_primary));
        dataSet.setValueTextSize(11f);
        dataSet.setValueFormatter(moneyFormatter);
        dataSet.setHighlightEnabled(false);

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.45f);
        chartIncomeExpense.setData(data);

        XAxis xAxis = chartIncomeExpense.getXAxis();
        xAxis.setValueFormatter(labelFormatter(new String[]{
                getString(R.string.home_income), getString(R.string.home_expenses)}, false));
        xAxis.setAxisMinimum(-0.5f);
        xAxis.setAxisMaximum(1.5f);
        xAxis.setLabelCount(2);
        chartIncomeExpense.animateY(500);
        chartIncomeExpense.invalidate();
    }

    private void renderDistribution() {
        List<CategoryTotal> totals = repository.expenseByCategory(month);
        legendContainer.removeAllViews();
        if (totals.isEmpty()) {
            chartDistribution.clear();
            chartDistribution.setVisibility(View.GONE);
            legendContainer.setVisibility(View.GONE);
            tvDistributionEmpty.setVisibility(View.VISIBLE);
            return;
        }
        chartDistribution.setVisibility(View.VISIBLE);
        legendContainer.setVisibility(View.VISIBLE);
        tvDistributionEmpty.setVisibility(View.GONE);

        double sum = 0;
        for (CategoryTotal total : totals) {
            sum += total.amount;
        }

        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < totals.size(); i++) {
            CategoryTotal total = totals.get(i);
            int sliceColor = color(PALETTE[i % PALETTE.length]);
            entries.add(new PieEntry((float) total.amount, total.displayName()));
            colors.add(sliceColor);

            View row = inflater.inflate(R.layout.item_legend, legendContainer, false);
            View dot = row.findViewById(R.id.legendDot);
            TextView tvName = row.findViewById(R.id.tvLegendName);
            TextView tvValue = row.findViewById(R.id.tvLegendValue);
            UiUtil.tintBackground(dot, sliceColor);
            tvName.setText(total.displayName());
            tvValue.setText(getString(R.string.reports_legend_value, Money.percent(total.amount, sum), Money.format(total.amount)));
            legendContainer.addView(row);
        }

        PieDataSet dataSet = new PieDataSet(entries, getString(R.string.reports_expense_distribution));
        dataSet.setColors(colors);
        dataSet.setSliceSpace(2f);
        dataSet.setSelectionShift(4f);
        dataSet.setDrawValues(false);

        chartDistribution.setData(new PieData(dataSet));
        chartDistribution.setCenterText(getString(R.string.reports_center_total, "Rs. " + Money.compact(sum)));
        chartDistribution.animateY(600);
        chartDistribution.invalidate();
    }

    private void renderTrend() {
        double[] totals = repository.monthlyExpenses(month, TREND_MONTHS);
        boolean hasData = false;
        for (double value : totals) {
            if (value > 0) {
                hasData = true;
                break;
            }
        }
        if (!hasData) {
            chartTrend.clear();
            chartTrend.setVisibility(View.GONE);
            tvTrendEmpty.setVisibility(View.VISIBLE);
            return;
        }
        chartTrend.setVisibility(View.VISIBLE);
        tvTrendEmpty.setVisibility(View.GONE);

        List<Entry> entries = new ArrayList<>();
        String[] labels = new String[TREND_MONTHS];
        for (int i = 0; i < TREND_MONTHS; i++) {
            YearMonth m = month.minusMonths(TREND_MONTHS - 1 - i);
            labels[i] = DateUtil.monthAbbr(m);
            entries.add(new Entry(i, (float) totals[i]));
        }

        LineDataSet dataSet = new LineDataSet(entries, getString(R.string.reports_spending_trends));
        int green = color(R.color.income_green);
        dataSet.setColor(green);
        dataSet.setLineWidth(2f);
        dataSet.setCircleColor(green);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawCircleHole(true);
        dataSet.setCircleHoleColor(color(R.color.surface));
        dataSet.setCircleHoleRadius(2f);
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(green);
        dataSet.setFillAlpha(35);
        dataSet.setValueTextColor(color(R.color.text_secondary));
        dataSet.setValueTextSize(10f);
        dataSet.setValueFormatter(compactFormatter);
        dataSet.setHighlightEnabled(false);
        dataSet.setMode(LineDataSet.Mode.LINEAR);

        chartTrend.setData(new LineData(dataSet));
        XAxis xAxis = chartTrend.getXAxis();
        xAxis.setValueFormatter(labelFormatter(labels, false));
        xAxis.setLabelCount(TREND_MONTHS);
        xAxis.setAxisMinimum(-0.3f);
        xAxis.setAxisMaximum(TREND_MONTHS - 0.7f);
        chartTrend.animateX(600);
        chartTrend.invalidate();
    }

    private void renderBudgetVsActual() {
        List<Budget> budgets = repository.getBudgets(month);
        if (budgets.isEmpty()) {
            chartBudget.clear();
            chartBudget.setVisibility(View.GONE);
            tvBudgetChartEmpty.setVisibility(View.VISIBLE);
            return;
        }
        chartBudget.setVisibility(View.VISIBLE);
        tvBudgetChartEmpty.setVisibility(View.GONE);

        List<BarEntry> budgetEntries = new ArrayList<>();
        List<BarEntry> actualEntries = new ArrayList<>();
        List<Integer> actualColors = new ArrayList<>();
        String[] labels = new String[budgets.size()];
        for (int i = 0; i < budgets.size(); i++) {
            Budget budget = budgets.get(i);
            budgetEntries.add(new BarEntry(i, (float) budget.amount));
            actualEntries.add(new BarEntry(i, (float) budget.spent));
            actualColors.add(color(budget.spent > budget.amount ? R.color.expense_red : R.color.income_green));
            labels[i] = shortLabel(budget.displayName());
        }

        BarDataSet budgetSet = new BarDataSet(budgetEntries, getString(R.string.label_budget));
        budgetSet.setColor(color(R.color.chart_gray));
        budgetSet.setDrawValues(false);
        budgetSet.setHighlightEnabled(false);

        BarDataSet actualSet = new BarDataSet(actualEntries, getString(R.string.label_actual));
        actualSet.setColors(actualColors);
        actualSet.setDrawValues(false);
        actualSet.setHighlightEnabled(false);

        float groupSpace = 0.3f;
        float barSpace = 0.05f;
        float barWidth = 0.3f;
        BarData data = new BarData(budgetSet, actualSet);
        data.setBarWidth(barWidth);
        chartBudget.setData(data);

        XAxis xAxis = chartBudget.getXAxis();
        xAxis.setValueFormatter(labelFormatter(labels, true));
        xAxis.setCenterAxisLabels(true);
        xAxis.setAxisMinimum(0f);
        xAxis.setAxisMaximum(data.getGroupWidth(groupSpace, barSpace) * budgets.size());
        xAxis.setLabelCount(Math.min(budgets.size(), 6));
        chartBudget.groupBars(0f, groupSpace, barSpace);

        chartBudget.setDragEnabled(budgets.size() > 5);
        chartBudget.fitScreen();
        chartBudget.setVisibleXRangeMaximum(5f);
        chartBudget.moveViewToX(0f);
        chartBudget.animateY(500);
        chartBudget.invalidate();
    }

    private static String shortLabel(String name) {
        return name.length() <= 7 ? name : name.substring(0, 6) + ".";
    }
}
