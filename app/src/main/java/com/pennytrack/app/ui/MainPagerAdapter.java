package com.pennytrack.app.ui;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.pennytrack.app.ui.budget.BudgetFragment;
import com.pennytrack.app.ui.home.HomeFragment;
import com.pennytrack.app.ui.reports.ReportsFragment;
import com.pennytrack.app.ui.transactions.CreditFragment;
import com.pennytrack.app.ui.transactions.DebitFragment;

public class MainPagerAdapter extends FragmentStateAdapter {

    public static final int TAB_HOME = 0;
    public static final int TAB_DEBIT = 1;
    public static final int TAB_CREDIT = 2;
    public static final int TAB_BUDGET = 3;
    public static final int TAB_REPORTS = 4;
    public static final int TAB_COUNT = 5;

    public MainPagerAdapter(@NonNull FragmentActivity activity) {
        super(activity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case TAB_DEBIT:
                return new DebitFragment();
            case TAB_CREDIT:
                return new CreditFragment();
            case TAB_BUDGET:
                return new BudgetFragment();
            case TAB_REPORTS:
                return new ReportsFragment();
            default:
                return new HomeFragment();
        }
    }

    @Override
    public int getItemCount() {
        return TAB_COUNT;
    }
}
