package com.pennytrack.app.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.google.firebase.auth.FirebaseAuth;
import com.pennytrack.app.R;
import com.pennytrack.app.data.FinanceRepository;
import com.pennytrack.app.ui.auth.LoginActivity;
import com.pennytrack.app.ui.dialogs.ProfileDialog;
import com.pennytrack.app.ui.home.HomeFragment;
import com.pennytrack.app.ui.notifications.NotificationsActivity;
import com.pennytrack.app.ui.transactions.CreditFragment;
import com.pennytrack.app.ui.transactions.DebitFragment;

public class MainActivity extends AppCompatActivity implements HomeFragment.Host {

    private static final int[] TAB_TITLES = {
            R.string.tab_home, R.string.tab_debit, R.string.tab_credit, R.string.tab_budget, R.string.tab_reports
    };

    private static final int[] TAB_ICONS = {
            R.drawable.ic_tab_home, R.drawable.ic_tab_debit, R.drawable.ic_tab_credit,
            R.drawable.ic_tab_budget, R.drawable.ic_tab_reports
    };

    private ViewPager2 viewPager;
    private FinanceRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            openLogin();
            return;
        }
        setContentView(R.layout.activity_main);
        repository = FinanceRepository.get(this);

        viewPager = findViewById(R.id.viewPager);
        TabLayout tabLayout = findViewById(R.id.tabLayout);
        viewPager.setAdapter(new MainPagerAdapter(this));
        viewPager.setOffscreenPageLimit(MainPagerAdapter.TAB_COUNT - 1);
        viewPager.setUserInputEnabled(false);
        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            tab.setText(TAB_TITLES[position]);
            tab.setIcon(TAB_ICONS[position]);
        }).attach();

        if (savedInstanceState == null) {
            repository.syncWithCloud(null);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (repository != null) {
            repository.refreshNotifications();
        }
    }

    @Override
    public void openTab(int tab, boolean openAddForm) {
        viewPager.setCurrentItem(tab, false);
        if (!openAddForm) {
            return;
        }
        if (tab == MainPagerAdapter.TAB_DEBIT) {
            getSupportFragmentManager().setFragmentResult(DebitFragment.REQUEST_ADD, new Bundle());
        } else if (tab == MainPagerAdapter.TAB_CREDIT) {
            getSupportFragmentManager().setFragmentResult(CreditFragment.REQUEST_ADD, new Bundle());
        }
    }

    @Override
    public void openNotifications() {
        startActivity(new Intent(this, NotificationsActivity.class));
    }

    @Override
    public void showProfile() {
        ProfileDialog.show(this, this::logout);
    }

    private void logout() {
        FirebaseAuth.getInstance().signOut();
        openLogin();
    }

    private void openLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
