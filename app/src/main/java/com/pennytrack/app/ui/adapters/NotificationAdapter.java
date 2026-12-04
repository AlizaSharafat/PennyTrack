package com.pennytrack.app.ui.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.pennytrack.app.R;
import com.pennytrack.app.data.model.AppNotification;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.util.DateUtil;

import java.util.ArrayList;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.Holder> {

    public interface Listener {
        void onMarkRead(AppNotification notification);

        void onDelete(AppNotification notification);
    }

    private final List<AppNotification> items = new ArrayList<>();
    private final Listener listener;

    public NotificationAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<AppNotification> notifications) {
        items.clear();
        items.addAll(notifications);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    final class Holder extends RecyclerView.ViewHolder {
        private final View iconBox;
        private final ImageView ivIcon;
        private final TextView tvTitle;
        private final TextView tvMessage;
        private final TextView tvTime;
        private final View unreadDot;
        private final ImageButton btnMarkRead;
        private final ImageButton btnDelete;

        Holder(@NonNull View itemView) {
            super(itemView);
            iconBox = itemView.findViewById(R.id.iconBox);
            ivIcon = itemView.findViewById(R.id.ivIcon);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvMessage = itemView.findViewById(R.id.tvMessage);
            tvTime = itemView.findViewById(R.id.tvTime);
            unreadDot = itemView.findViewById(R.id.unreadDot);
            btnMarkRead = itemView.findViewById(R.id.btnMarkRead);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }

        void bind(AppNotification notification) {
            Context context = itemView.getContext();
            int iconRes;
            int colorRes;
            int bgRes;
            if (AppNotification.TYPE_BUDGET_OVER.equals(notification.type)) {
                iconRes = R.drawable.ic_warning;
                colorRes = R.color.expense_red;
                bgRes = R.color.expense_red_bg;
            } else if (AppNotification.TYPE_BUDGET_NEAR.equals(notification.type)) {
                iconRes = R.drawable.ic_warning;
                colorRes = R.color.warning_amber;
                bgRes = R.color.warning_amber_bg;
            } else if (AppNotification.TYPE_REMINDER.equals(notification.type)) {
                iconRes = R.drawable.ic_calendar;
                colorRes = R.color.info_blue;
                bgRes = R.color.info_blue_bg;
            } else {
                iconRes = R.drawable.ic_trending_up;
                colorRes = R.color.income_green;
                bgRes = R.color.income_green_bg;
            }
            ivIcon.setImageResource(iconRes);
            UiUtil.tint(ivIcon, UiUtil.color(context, colorRes));
            UiUtil.tintBackground(iconBox, UiUtil.color(context, bgRes));

            tvTitle.setText(notification.title);
            tvMessage.setText(notification.message);
            tvTime.setText(DateUtil.relative(notification.createdAt));

            boolean unread = !notification.read;
            itemView.setBackgroundResource(unread ? R.drawable.bg_row_unread : R.drawable.bg_row);
            unreadDot.setVisibility(unread ? View.VISIBLE : View.GONE);
            btnMarkRead.setVisibility(unread ? View.VISIBLE : View.GONE);
            tvTitle.setTextColor(UiUtil.color(context, unread ? R.color.text_primary : R.color.text_secondary));

            btnMarkRead.setOnClickListener(v -> listener.onMarkRead(notification));
            btnDelete.setOnClickListener(v -> listener.onDelete(notification));
            itemView.setOnClickListener(v -> {
                if (!notification.read) {
                    listener.onMarkRead(notification);
                }
            });
        }
    }
}
