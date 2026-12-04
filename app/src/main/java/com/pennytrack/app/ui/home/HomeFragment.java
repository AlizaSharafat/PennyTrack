package com.pennytrack.app.ui.home;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.pennytrack.app.R;
import com.pennytrack.app.data.DataChangeNotifier;
import com.pennytrack.app.data.FinanceRepository;
import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.data.model.UserProfile;
import com.pennytrack.app.ui.MainPagerAdapter;
import com.pennytrack.app.ui.UiUtil;
import com.pennytrack.app.ui.adapters.TransactionAdapter;
import com.pennytrack.app.ui.dialogs.TransactionDetailDialog;
import com.pennytrack.app.util.DateUtil;
import com.pennytrack.app.util.Money;

import java.time.YearMonth;
import java.util.List;

public class HomeFragment extends Fragment implements DataChangeNotifier.Listener {

    public interface Host {
        void openTab(int tab, boolean openAddForm);

        void openNotifications();

        void showProfile();
    }

    private static final int RECENT_LIMIT = 10;

    private Host host;
    private FinanceRepository repository;
    private TransactionAdapter adapter;

    private TextView tvGreeting;
    private TextView tvName;
    private TextView tvBalance;
    private TextView tvNetMonth;
    private ImageView ivNetTrend;
    private TextView tvMonthIncome;
    private TextView tvMonthExpense;
    private TextView tvSpendPercent;
    private TextView tvSpent;
    private TextView tvBudget;
    private TextView tvRemaining;
    private TextView tvRecentEmpty;
    private LinearProgressIndicator pbSpending;
    private View unreadDot;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        if (context instanceof Host) {
            host = (Host) context;
        }
    }

    @Override
    public void onDetach() {
        super.onDetach();
        host = null;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = FinanceRepository.get(requireContext());

        tvGreeting = view.findViewById(R.id.tvGreeting);
        tvName = view.findViewById(R.id.tvName);
        tvBalance = view.findViewById(R.id.tvBalance);
        tvNetMonth = view.findViewById(R.id.tvNetMonth);
        ivNetTrend = view.findViewById(R.id.ivNetTrend);
        tvMonthIncome = view.findViewById(R.id.tvMonthIncome);
        tvMonthExpense = view.findViewById(R.id.tvMonthExpense);
        tvSpendPercent = view.findViewById(R.id.tvSpendPercent);
        tvSpent = view.findViewById(R.id.tvSpent);
        tvBudget = view.findViewById(R.id.tvBudget);
        tvRemaining = view.findViewById(R.id.tvRemaining);
        tvRecentEmpty = view.findViewById(R.id.tvRecentEmpty);
        pbSpending = view.findViewById(R.id.pbSpending);
        unreadDot = view.findViewById(R.id.unreadDot);

        RecyclerView rvRecent = view.findViewById(R.id.rvRecent);
        rvRecent.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new TransactionAdapter(true, transaction -> TransactionDetailDialog.show(requireContext(), transaction));
        rvRecent.setAdapter(adapter);

        view.findViewById(R.id.btnNotifications).setOnClickListener(v -> {
            if (host != null) {
                host.openNotifications();
            }
        });
        view.findViewById(R.id.btnProfile).setOnClickListener(v -> {
            if (host != null) {
                host.showProfile();
            }
        });
        view.findViewById(R.id.cardIncome).setOnClickListener(v -> navigate(MainPagerAdapter.TAB_CREDIT, false));
        view.findViewById(R.id.cardExpense).setOnClickListener(v -> navigate(MainPagerAdapter.TAB_DEBIT, false));
        view.findViewById(R.id.btnQuickIncome).setOnClickListener(v -> navigate(MainPagerAdapter.TAB_CREDIT, true));
        view.findViewById(R.id.btnQuickExpense).setOnClickListener(v -> navigate(MainPagerAdapter.TAB_DEBIT, true));

        DataChangeNotifier.register(this);
        refresh();
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    public void onDestroyView() {
        DataChangeNotifier.unregister(this);
        super.onDestroyView();
    }

    @Override
    public void onDataChanged() {
        refresh();
    }

    private void navigate(int tab, boolean openAddForm) {
        if (host != null) {
            host.openTab(tab, openAddForm);
        }
    }

    private void refresh() {
        Context context = getContext();
        if (context == null || getView() == null) {
            return;
        }

        tvGreeting.setText(DateUtil.greeting());
        tvName.setText(firstName());

        double balance = repository.sumAll(Transaction.CREDIT) - repository.sumAll(Transaction.DEBIT);
        tvBalance.setText(Money.format(balance));

        YearMonth month = YearMonth.now();
        double income = repository.sum(Transaction.CREDIT, month);
        double expense = repository.sum(Transaction.DEBIT, month);
        double net = income - expense;
        int netColor = UiUtil.color(context, net >= 0 ? R.color.income_green : R.color.expense_red);
        tvNetMonth.setText(getString(R.string.home_net_month, Money.signed(net, net >= 0)));
        tvNetMonth.setTextColor(netColor);
        ivNetTrend.setImageResource(net >= 0 ? R.drawable.ic_trending_up : R.drawable.ic_trending_down);
        UiUtil.tint(ivNetTrend, netColor);

        tvMonthIncome.setText(Money.format(income));
        tvMonthExpense.setText(Money.format(expense));

        double budget = repository.totalBudget(month);
        tvSpent.setText(Money.format(expense));
        if (budget > 0) {
            double remaining = budget - expense;
            int percent = Money.percent(expense, budget);
            tvBudget.setText(Money.format(budget));
            tvRemaining.setText(Money.format(remaining));
            tvRemaining.setTextColor(UiUtil.color(context, remaining >= 0 ? R.color.income_green : R.color.expense_red));
            tvSpendPercent.setText(getString(R.string.percent_value, percent));
            UiUtil.setProgress(pbSpending, percent, UiUtil.levelColor(context, UiUtil.levelFor(expense, budget)));
        } else {
            tvBudget.setText(R.string.not_set);
            tvRemaining.setText(R.string.not_set);
            tvRemaining.setTextColor(UiUtil.color(context, R.color.text_secondary));
            tvSpendPercent.setText(getString(R.string.percent_value, 0));
            UiUtil.setProgress(pbSpending, 0, UiUtil.color(context, R.color.income_green));
        }

        List<Transaction> recent = repository.getRecentTransactions(RECENT_LIMIT);
        adapter.submit(recent, false);
        tvRecentEmpty.setVisibility(recent.isEmpty() ? View.VISIBLE : View.GONE);
        unreadDot.setVisibility(repository.unreadCount() > 0 ? View.VISIBLE : View.GONE);
    }

    private String firstName() {
        UserProfile profile = repository.getProfile();
        String name = profile != null ? profile.name : null;
        if (name == null || name.trim().isEmpty()) {
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            name = user != null ? user.getDisplayName() : null;
        }
        if (name == null || name.trim().isEmpty()) {
            return getString(R.string.home_default_name);
        }
        String trimmed = name.trim();
        int space = trimmed.indexOf(' ');
        return space > 0 ? trimmed.substring(0, space) : trimmed;
    }
}
