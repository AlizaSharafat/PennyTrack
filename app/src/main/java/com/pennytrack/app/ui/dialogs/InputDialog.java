package com.pennytrack.app.ui.dialogs;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.pennytrack.app.R;

public final class InputDialog {

    public interface Validator {
        String validate(String value);
    }

    public interface OnInputListener {
        void onInput(String value);
    }

    private InputDialog() {
    }

    public static void show(Context context, String title, String message, String hint, String prefill,
                            int inputType, String positiveLabel, Validator validator, OnInputListener listener) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_input, null);
        TextView tvMessage = view.findViewById(R.id.tvInputMessage);
        TextInputLayout tilInput = view.findViewById(R.id.tilInput);
        TextInputEditText etInput = view.findViewById(R.id.etInput);

        if (message != null && !message.isEmpty()) {
            tvMessage.setVisibility(View.VISIBLE);
            tvMessage.setText(message);
        }
        tilInput.setHint(hint);
        etInput.setInputType(inputType);
        if (prefill != null) {
            etInput.setText(prefill);
            etInput.setSelection(prefill.length());
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(view)
                .setPositiveButton(positiveLabel, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String value = etInput.getText() == null ? "" : etInput.getText().toString().trim();
            String error = validator == null ? null : validator.validate(value);
            if (error != null) {
                tilInput.setError(error);
                return;
            }
            tilInput.setError(null);
            dialog.dismiss();
            listener.onInput(value);
        }));
        dialog.show();
    }
}
