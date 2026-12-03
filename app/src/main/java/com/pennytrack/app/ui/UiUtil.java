package com.pennytrack.app.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.widget.ImageViewCompat;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.pennytrack.app.R;
import com.pennytrack.app.data.model.Budget;

public final class UiUtil {

    private UiUtil() {
    }

    public static int color(Context context, int colorRes) {
        return ContextCompat.getColor(context, colorRes);
    }

    public static void tint(ImageView view, int color) {
        ImageViewCompat.setImageTintList(view, ColorStateList.valueOf(color));
    }

    public static void tintBackground(View view, int color) {
        ViewCompat.setBackgroundTintList(view, ColorStateList.valueOf(color));
    }

    public static int levelColor(Context context, int level) {
        switch (level) {
            case Budget.LEVEL_OVER:
                return color(context, R.color.expense_red);
            case Budget.LEVEL_NEAR:
                return color(context, R.color.warning_amber);
            default:
                return color(context, R.color.income_green);
        }
    }

    public static int levelFor(double spent, double limit) {
        if (limit <= 0) {
            return spent > 0 ? Budget.LEVEL_OVER : Budget.LEVEL_OK;
        }
        double ratio = spent / limit;
        if (ratio >= 1.0) {
            return Budget.LEVEL_OVER;
        }
        if (ratio >= 0.8) {
            return Budget.LEVEL_NEAR;
        }
        return Budget.LEVEL_OK;
    }

    public static void setProgress(LinearProgressIndicator indicator, int percent, int color) {
        indicator.setIndicatorColor(color);
        indicator.setProgressCompat(Math.max(0, Math.min(percent, 100)), false);
    }

    public static void addRow(LinearLayout container, String label, String value, Integer valueColor) {
        View row = LayoutInflater.from(container.getContext()).inflate(R.layout.view_label_value, container, false);
        TextView tvLabel = row.findViewById(R.id.tvRowLabel);
        TextView tvValue = row.findViewById(R.id.tvRowValue);
        tvLabel.setText(label);
        tvValue.setText(value);
        if (valueColor != null) {
            tvValue.setTextColor(valueColor);
        }
        container.addView(row);
    }
}
