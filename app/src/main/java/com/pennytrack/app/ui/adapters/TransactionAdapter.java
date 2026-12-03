package com.pennytrack.app.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.pennytrack.app.R;
import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.util.DateUtil;
import com.pennytrack.app.util.IconCatalog;
import com.pennytrack.app.util.Money;

import java.util.ArrayList;
import java.util.List;

public class TransactionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnTransactionClickListener {
        void onTransactionClick(Transaction transaction);
    }

    private static final int VIEW_HEADER = 0;
    private static final int VIEW_ITEM = 1;

    private final List<Object> rows = new ArrayList<>();
    private final boolean showTypeTag;
    private final OnTransactionClickListener listener;

    public TransactionAdapter(boolean showTypeTag, OnTransactionClickListener listener) {
        this.showTypeTag = showTypeTag;
        this.listener = listener;
    }

    public void submit(List<Transaction> transactions, boolean groupByDay) {
        rows.clear();
        DayHeader header = null;
        for (Transaction transaction : transactions) {
            if (groupByDay) {
                if (header == null || header.day != transaction.date) {
                    header = new DayHeader(transaction.date);
                    rows.add(header);
                }
                header.total += transaction.isCredit() ? transaction.amount : -transaction.amount;
            }
            rows.add(transaction);
        }
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return rows.get(position) instanceof DayHeader ? VIEW_HEADER : VIEW_ITEM;
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == VIEW_HEADER) {
            return new HeaderHolder(inflater.inflate(R.layout.item_day_header, parent, false));
        }
        return new ItemHolder(inflater.inflate(R.layout.item_transaction, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Object row = rows.get(position);
        if (holder instanceof HeaderHolder) {
            ((HeaderHolder) holder).bind((DayHeader) row);
        } else {
            ((ItemHolder) holder).bind((Transaction) row);
        }
    }

    private static final class DayHeader {
        final long day;
        double total;

        DayHeader(long day) {
            this.day = day;
        }
    }

    static final class HeaderHolder extends RecyclerView.ViewHolder {
        private final TextView tvDay;
        private final TextView tvTotal;

        HeaderHolder(@NonNull View itemView) {
            super(itemView);
            tvDay = itemView.findViewById(R.id.tvDay);
            tvTotal = itemView.findViewById(R.id.tvDayTotal);
        }

        void bind(DayHeader header) {
            Context context = itemView.getContext();
            boolean positive = header.total >= 0;
            tvDay.setText(DateUtil.header(header.day));
            tvTotal.setText(Money.signed(header.total, positive));
            tvTotal.setTextColor(UiUtil.color(context, positive ? R.color.income_green : R.color.expense_red));
        }
    }

    final class ItemHolder extends RecyclerView.ViewHolder {
        private final ImageView ivIcon;
        private final TextView tvTitle;
        private final TextView tvSubtitle;
        private final TextView tvAmount;
        private final TextView tvType;

        ItemHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.ivIcon);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvSubtitle = itemView.findViewById(R.id.tvSubtitle);
            tvAmount = itemView.findViewById(R.id.tvAmount);
            tvType = itemView.findViewById(R.id.tvType);
        }

        void bind(Transaction transaction) {
            Context context = itemView.getContext();
            boolean credit = transaction.isCredit();
            int accent = UiUtil.color(context, credit ? R.color.income_green : R.color.expense_red);

            ivIcon.setImageResource(IconCatalog.resFor(transaction.categoryIcon));
            UiUtil.tint(ivIcon, accent);
            tvTitle.setText(transaction.title());
            tvSubtitle.setText(context.getString(R.string.transaction_subtitle,
                    transaction.displayCategory(), DateUtil.friendly(transaction.date)));
            tvAmount.setText(Money.signed(transaction.amount, credit));
            tvAmount.setTextColor(accent);

            if (showTypeTag) {
                tvType.setVisibility(View.VISIBLE);
                tvType.setText(credit ? R.string.type_credit : R.string.type_debit);
                tvType.setTextColor(accent);
                UiUtil.tintBackground(tvType, UiUtil.color(context, credit ? R.color.income_green_bg : R.color.expense_red_bg));
            } else {
                tvType.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onTransactionClick(transaction);
                }
            });
        }
    }
}
