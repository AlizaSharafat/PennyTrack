package com.pennytrack.app.ui.dialogs;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.pennytrack.app.R;
import com.pennytrack.app.data.FinanceRepository;
import com.pennytrack.app.data.model.UserProfile;
import com.pennytrack.app.ui.UiUtil;

public final class ProfileDialog {

    public interface Listener {
        void onLogout();
    }

    private ProfileDialog() {
    }

    public static void show(Context context, Listener listener) {
        FinanceRepository repository = FinanceRepository.get(context);
        UserProfile profile = repository.getProfile();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        View view = LayoutInflater.from(context).inflate(R.layout.dialog_profile, null);
        TextView tvName = view.findViewById(R.id.tvProfileName);
        TextView tvEmail = view.findViewById(R.id.tvProfileEmail);
        LinearLayout rows = view.findViewById(R.id.profileRows);
        MaterialButton btnSync = view.findViewById(R.id.btnSyncNow);
        MaterialButton btnLogout = view.findViewById(R.id.btnLogout);

        String name = profile != null && profile.name != null ? profile.name
                : user != null && user.getDisplayName() != null ? user.getDisplayName() : "";
        String email = profile != null && profile.email != null ? profile.email
                : user != null && user.getEmail() != null ? user.getEmail() : "";
        tvName.setText(name);
        tvEmail.setText(email);

        if (profile != null) {
            UiUtil.addRow(rows, context.getString(R.string.label_gender), valueOrDash(profile.gender), null);
            UiUtil.addRow(rows, context.getString(R.string.hint_age),
                    profile.age > 0 ? String.valueOf(profile.age) : "-", null);
            UiUtil.addRow(rows, context.getString(R.string.label_account), valueOrDash(profile.accountName), null);
        } else {
            rows.setVisibility(View.GONE);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(view)
                .setNegativeButton(R.string.action_close, null)
                .create();

        btnSync.setOnClickListener(v -> {
            btnSync.setEnabled(false);
            btnSync.setText(R.string.syncing);
            repository.syncWithCloud((success, message) -> {
                btnSync.setEnabled(true);
                btnSync.setText(R.string.sync_now);
                String text = success ? context.getString(R.string.sync_success)
                        : context.getString(R.string.sync_failed, message == null ? "" : message);
                Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
            });
        });

        btnLogout.setOnClickListener(v -> new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.logout_title)
                .setMessage(R.string.logout_message)
                .setPositiveButton(R.string.action_logout, (d, which) -> {
                    dialog.dismiss();
                    listener.onLogout();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show());

        dialog.show();
    }

    private static String valueOrDash(String value) {
        return value == null || value.trim().isEmpty() ? "-" : value;
    }
}
