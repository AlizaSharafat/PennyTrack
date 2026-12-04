package com.pennytrack.app.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.pennytrack.app.R;
import com.pennytrack.app.data.model.Budget;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.util.IconCatalog;
import com.pennytrack.app.util.Money;

import java.util.ArrayList;
import java.util.List;

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.Holder> {

    public interface OnBudgetClickListener {
        void onBudgetClick(Budget budget);
    }

    private final List<Budget> budgets = new ArrayList<>();
    private final OnBudgetClickListener listener;

    public BudgetAdapter(OnBudgetClickListener listener) {
        this.listener = listener;
    }

    public void submit(List<Budget> items) {
        budgets.clear();
        budgets.addAll(items);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_budget, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(budgets.get(position));
    }

    @Override
    public int getItemCount() {
        return budgets.size();
    }

    final class Holder extends RecyclerView.ViewHolder {
        private final ImageView ivIcon;
        private final TextView tvName;
        private final TextView tvTag;
        private final TextView tvSpent;
        private final TextView tvRemainingAmount;
        private final TextView tvRemainingLabel;
        private final TextView tvPercent;
        private final LinearProgressIndicator pbBudget;

        Holder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.ivIcon);
            tvName = itemView.findViewById(R.id.tvName);
            tvTag = itemView.findViewById(R.id.tvTag);
            tvSpent = itemView.findViewById(R.id.tvSpent);
            tvRemainingAmount = itemView.findViewById(R.id.tvRemainingAmount);
            tvRemainingLabel = itemView.findViewById(R.id.tvRemainingLabel);
            tvPercent = itemView.findViewById(R.id.tvPercent);
            pbBudget = itemView.findViewById(R.id.pbBudget);
        }

        void bind(Budget budget) {
            Context context = itemView.getContext();
            int level = budget.level();
            int levelColor = UiUtil.levelColor(context, level);
            int primary = UiUtil.color(context, R.color.text_primary);

            ivIcon.setImageResource(IconCatalog.resFor(budget.categoryIcon));
            UiUtil.tint(ivIcon, levelColor);
            tvName.setText(budget.displayName());
            tvSpent.setText(context.getString(R.string.budget_spent_of,
                    Money.format(budget.spent), Money.format(budget.amount)));

            double remaining = budget.remaining();
            if (remaining < 0) {
                tvRemainingAmount.setText(Money.signed(-remaining, true));
                tvRemainingAmount.setTextColor(levelColor);
                tvRemainingLabel.setText(R.string.budget_over_limit);
            } else {
                tvRemainingAmount.setText(Money.format(remaining));
                tvRemainingAmount.setTextColor(level == Budget.LEVEL_OK ? primary : levelColor);
                tvRemainingLabel.setText(R.string.budget_remaining_label);
            }
            tvRemainingLabel.setTextColor(levelColor);

            if (level == Budget.LEVEL_OK) {
                tvTag.setVisibility(View.GONE);
            } else {
                tvTag.setVisibility(View.VISIBLE);
                if (level == Budget.LEVEL_NEAR) {
                    tvTag.setText(R.string.budget_tag_near);
                } else {
                    tvTag.setText(remaining < 0 ? R.string.budget_tag_over : R.string.budget_tag_reached);
                }
                tvTag.setTextColor(levelColor);
                UiUtil.tintBackground(tvTag, UiUtil.color(context,
                        level == Budget.LEVEL_NEAR ? R.color.warning_amber_bg : R.color.expense_red_bg));
            }

            int percent = budget.percent();
            tvPercent.setText(context.getString(R.string.percent_value, percent));
            UiUtil.setProgress(pbBudget, percent, levelColor);

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onBudgetClick(budget);
                }
            });
        }
    }
}
