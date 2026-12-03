package com.pennytrack.app.ui.dialogs;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.NumberPicker;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.pennytrack.app.R;
import com.pennytrack.app.util.DateUtil;

import java.time.YearMonth;

public final class MonthYearPickerDialog {

    public interface Listener {
        void onMonthPicked(YearMonth month);
    }

    private static final int MIN_YEAR = 2000;
    private static final int MAX_YEAR = 2100;

    private MonthYearPickerDialog() {
    }

    public static void show(Context context, YearMonth initial, Listener listener) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_month_year, null);
        NumberPicker npMonth = view.findViewById(R.id.npMonth);
        NumberPicker npYear = view.findViewById(R.id.npYear);

        String[] months = new String[12];
        for (int i = 0; i < 12; i++) {
            months[i] = DateUtil.monthAbbr(YearMonth.of(2000, i + 1));
        }
        npMonth.setMinValue(1);
        npMonth.setMaxValue(12);
        npMonth.setDisplayedValues(months);
        npMonth.setValue(initial.getMonthValue());

        npYear.setMinValue(MIN_YEAR);
        npYear.setMaxValue(MAX_YEAR);
        npYear.setWrapSelectorWheel(false);
        npYear.setValue(Math.max(MIN_YEAR, Math.min(MAX_YEAR, initial.getYear())));

        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.pick_month)
                .setView(view)
                .setPositiveButton(R.string.action_ok, (d, which) ->
                        listener.onMonthPicked(YearMonth.of(npYear.getValue(), npMonth.getValue())))
                .setNeutralButton(R.string.this_month, (d, which) -> listener.onMonthPicked(YearMonth.now()))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
