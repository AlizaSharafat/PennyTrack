package com.pennytrack.app.ui.notifications;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.pennytrack.app.R;
import com.pennytrack.app.data.DataChangeNotifier;
import com.pennytrack.app.data.FinanceRepository;
import com.pennytrack.app.data.model.AppNotification;
import com.pennytrack.app.ui.adapters.NotificationAdapter;

import java.util.List;

public class NotificationsActivity extends AppCompatActivity implements DataChangeNotifier.Listener {

    private FinanceRepository repository;
    private NotificationAdapter adapter;
    private TextView tvUnreadSummary;
    private View emptyView;
    private List<AppNotification> current;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            finish();
            return;
        }
        setContentView(R.layout.activity_notifications);
        repository = FinanceRepository.get(this);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());
        toolbar.inflateMenu(R.menu.menu_notifications);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_mark_all_read) {
                markAllRead();
                return true;
            }
            if (item.getItemId() == R.id.action_clear_all) {
                confirmClearAll();
                return true;
            }
            return false;
        });

        tvUnreadSummary = findViewById(R.id.tvUnreadSummary);
        emptyView = findViewById(R.id.emptyNotifications);

        RecyclerView rvNotifications = findViewById(R.id.rvNotifications);
        rvNotifications.setLayoutManager(new LinearLayoutManager(this));
        adapter = new NotificationAdapter(new NotificationAdapter.Listener() {
            @Override
            public void onMarkRead(AppNotification notification) {
                repository.markRead(notification);
            }

            @Override
            public void onDelete(AppNotification notification) {
                repository.deleteNotification(notification);
                Toast.makeText(NotificationsActivity.this, R.string.notification_deleted, Toast.LENGTH_SHORT).show();
            }
        });
        rvNotifications.setAdapter(adapter);

        DataChangeNotifier.register(this);
        repository.refreshNotifications();
        refresh();
    }

    @Override
    protected void onDestroy() {
        DataChangeNotifier.unregister(this);
        super.onDestroy();
    }

    @Override
    public void onDataChanged() {
        refresh();
    }

    private void refresh() {
        if (repository == null || isFinishing()) {
            return;
        }
        current = repository.getNotifications();
        adapter.submit(current);
        emptyView.setVisibility(current.isEmpty() ? View.VISIBLE : View.GONE);

        int unread = repository.unreadCount();
        if (current.isEmpty()) {
            tvUnreadSummary.setText("");
        } else if (unread == 0) {
            tvUnreadSummary.setText(R.string.notifications_all_read);
        } else {
            tvUnreadSummary.setText(getResources().getQuantityString(R.plurals.notifications_unread, unread, unread));
        }
    }

    private void markAllRead() {
        if (repository.unreadCount() == 0) {
            Toast.makeText(this, R.string.notifications_nothing_unread, Toast.LENGTH_SHORT).show();
            return;
        }
        repository.markAllRead();
    }

    private void confirmClearAll() {
        if (current == null || current.isEmpty()) {
            Toast.makeText(this, R.string.notifications_nothing_to_clear, Toast.LENGTH_SHORT).show();
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.notifications_clear_title)
                .setMessage(R.string.notifications_clear_message)
                .setPositiveButton(R.string.notifications_clear_all, (d, which) -> repository.clearNotifications())
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
