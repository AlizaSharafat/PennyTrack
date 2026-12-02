package com.pennytrack.app.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.pennytrack.app.data.model.AppNotification;
import com.pennytrack.app.data.model.Budget;
import com.pennytrack.app.data.model.Category;
import com.pennytrack.app.data.model.CategoryTotal;
import com.pennytrack.app.data.model.Transaction;
import com.pennytrack.app.data.model.UserProfile;
import com.pennytrack.app.util.DateUtil;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class FinanceRepository {

    private static final String TX_SELECT =
            "SELECT t.*, c.name AS category_name, c.icon AS category_icon FROM transactions t "
                    + "LEFT JOIN categories c ON c.id = t.category_id AND c.user_id = t.user_id "
                    + "WHERE t.user_id = ? AND t.deleted = 0";

    private static final String BUDGET_SELECT =
            "SELECT b.*, c.name AS category_name, c.icon AS category_icon, "
                    + "(SELECT COALESCE(SUM(t.amount), 0) FROM transactions t WHERE t.user_id = b.user_id "
                    + "AND t.deleted = 0 AND t.type = 'DEBIT' AND t.category_id = b.category_id "
                    + "AND t.date BETWEEN ? AND ?) AS spent "
                    + "FROM budgets b LEFT JOIN categories c ON c.id = b.category_id AND c.user_id = b.user_id "
                    + "WHERE b.user_id = ? AND b.deleted = 0 AND b.month = ? AND b.year = ?";

    private static FinanceRepository instance;

    private final DatabaseHelper helper;
    private final CloudSync cloud;

    private FinanceRepository(Context context) {
        helper = DatabaseHelper.getInstance(context);
        cloud = new CloudSync();
    }

    public static synchronized FinanceRepository get(Context context) {
        if (instance == null) {
            instance = new FinanceRepository(context.getApplicationContext());
        }
        return instance;
    }

    public String uid() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        return user == null ? "" : user.getUid();
    }

    private SQLiteDatabase db() {
        return helper.getWritableDatabase();
    }

    private static long now() {
        return System.currentTimeMillis();
    }

    private void write(String table, ContentValues values, boolean push) {
        String uid = uid();
        if (uid.isEmpty()) {
            return;
        }
        values.put("user_id", uid);
        db().insertWithOnConflict(table, null, values, SQLiteDatabase.CONFLICT_REPLACE);
        if (push) {
            cloud.push(table, values);
        }
    }

    void writeLocal(String table, ContentValues values) {
        write(table, values, false);
    }

    void runInTransaction(Runnable work) {
        SQLiteDatabase db = db();
        db.beginTransaction();
        try {
            work.run();
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    Map<String, ContentValues> readRows(String table) {
        Map<String, ContentValues> rows = new HashMap<>();
        String[][] columns = DatabaseHelper.TABLES.get(table);
        if (columns == null) {
            return rows;
        }
        try (Cursor c = db().query(table, null, "user_id = ?", new String[]{uid()}, null, null, null)) {
            while (c.moveToNext()) {
                ContentValues values = new ContentValues();
                for (String[] column : columns) {
                    int index = c.getColumnIndex(column[0]);
                    if (index < 0 || c.isNull(index)) {
                        continue;
                    }
                    switch (column[1]) {
                        case DatabaseHelper.INTEGER:
                            values.put(column[0], c.getLong(index));
                            break;
                        case DatabaseHelper.REAL:
                            values.put(column[0], c.getDouble(index));
                            break;
                        default:
                            values.put(column[0], c.getString(index));
                            break;
                    }
                }
                rows.put(values.getAsString("id"), values);
            }
        }
        return rows;
    }

    public void syncWithCloud(CloudSync.Callback callback) {
        cloud.syncAll(this, (success, message) -> {
            if (success) {
                NotificationEngine.evaluate(this, Collections.emptyList());
            }
            DataChangeNotifier.notifyChanged();
            if (callback != null) {
                callback.onComplete(success, message);
            }
        });
    }

    public void refreshNotifications() {
        NotificationEngine.evaluate(this, Collections.emptyList());
        DataChangeNotifier.notifyChanged();
    }

    private void afterChange(YearMonth... months) {
        List<YearMonth> list = new ArrayList<>();
        for (YearMonth month : months) {
            if (month != null) {
                list.add(month);
            }
        }
        NotificationEngine.evaluate(this, list);
        DataChangeNotifier.notifyChanged();
    }

    private static String str(Cursor c, String column) {
        int index = c.getColumnIndex(column);
        return index < 0 || c.isNull(index) ? null : c.getString(index);
    }

    private static long lng(Cursor c, String column) {
        int index = c.getColumnIndex(column);
        return index < 0 || c.isNull(index) ? 0L : c.getLong(index);
    }

    private static double dbl(Cursor c, String column) {
        int index = c.getColumnIndex(column);
        return index < 0 || c.isNull(index) ? 0d : c.getDouble(index);
    }

    private double scalar(String sql, String... args) {
        try (Cursor c = db().rawQuery(sql, args)) {
            return c.moveToFirst() ? c.getDouble(0) : 0d;
        }
    }

    public UserProfile getProfile() {
        String uid = uid();
        try (Cursor c = db().query(DatabaseHelper.USERS, null, "id = ? AND user_id = ?",
                new String[]{uid, uid}, null, null, null)) {
            if (!c.moveToFirst()) {
                return null;
            }
            UserProfile profile = new UserProfile();
            profile.id = str(c, "id");
            profile.name = str(c, "name");
            profile.email = str(c, "email");
            profile.gender = str(c, "gender");
            profile.age = (int) lng(c, "age");
            profile.accountName = str(c, "account_name");
            profile.createdAt = lng(c, "created_at");
            profile.updatedAt = lng(c, "updated_at");
            return profile;
        }
    }

    public void saveProfile(UserProfile profile) {
        long time = now();
        if (profile.createdAt == 0) {
            profile.createdAt = time;
        }
        profile.updatedAt = time;
        ContentValues values = new ContentValues();
        values.put("id", profile.id);
        values.put("name", profile.name);
        values.put("email", profile.email);
        values.put("gender", profile.gender);
        values.put("age", (long) profile.age);
        values.put("account_name", profile.accountName);
        values.put("created_at", profile.createdAt);
        values.put("updated_at", profile.updatedAt);
        values.put("deleted", 0L);
        write(DatabaseHelper.USERS, values, true);
        DataChangeNotifier.notifyChanged();
    }

    private static Category readCategory(Cursor c) {
        Category category = new Category();
        category.id = str(c, "id");
        category.name = str(c, "name");
        category.type = str(c, "type");
        category.icon = str(c, "icon");
        category.budget = dbl(c, "budget");
        category.createdAt = lng(c, "created_at");
        category.updatedAt = lng(c, "updated_at");
        return category;
    }

    private static ContentValues categoryValues(Category category) {
        ContentValues values = new ContentValues();
        values.put("id", category.id);
        values.put("name", category.name);
        values.put("type", category.type);
        values.put("icon", category.icon);
        values.put("budget", category.budget);
        values.put("created_at", category.createdAt);
        values.put("updated_at", category.updatedAt);
        values.put("deleted", 0L);
        return values;
    }

    public List<Category> getCategories(String type) {
        List<Category> list = new ArrayList<>();
        try (Cursor c = db().query(DatabaseHelper.CATEGORIES, null, "user_id = ? AND type = ? AND deleted = 0",
                new String[]{uid(), type}, null, null, "name COLLATE NOCASE")) {
            while (c.moveToNext()) {
                list.add(readCategory(c));
            }
        }
        return list;
    }

    public Category getCategory(String id) {
        try (Cursor c = db().query(DatabaseHelper.CATEGORIES, null, "user_id = ? AND id = ?",
                new String[]{uid(), id}, null, null, null)) {
            return c.moveToFirst() ? readCategory(c) : null;
        }
    }

    public boolean categoryExists(String type, String name) {
        try (Cursor c = db().rawQuery("SELECT 1 FROM categories WHERE user_id = ? AND type = ? AND deleted = 0 "
                + "AND name = ? COLLATE NOCASE LIMIT 1", new String[]{uid(), type, name.trim()})) {
            return c.moveToFirst();
        }
    }

    public Category addCategory(String type, String name, String icon, double budget, YearMonth budgetMonth) {
        long time = now();
        Category category = new Category(UUID.randomUUID().toString(), name.trim(), type, icon);
        category.budget = budget;
        category.createdAt = time;
        category.updatedAt = time;
        write(DatabaseHelper.CATEGORIES, categoryValues(category), true);
        if (Transaction.DEBIT.equals(type) && budget > 0 && budgetMonth != null
                && getBudget(category.id, budgetMonth) == null) {
            Budget b = new Budget();
            b.categoryId = category.id;
            b.month = budgetMonth.getMonthValue();
            b.year = budgetMonth.getYear();
            b.amount = budget;
            b.id = Budget.makeId(b.categoryId, b.month, b.year);
            b.createdAt = time;
            b.updatedAt = time;
            write(DatabaseHelper.BUDGETS, budgetValues(b, false), true);
        }
        afterChange(budgetMonth);
        return category;
    }

    public void seedDefaultCategories() {
        if (!getCategories(Transaction.DEBIT).isEmpty() || !getCategories(Transaction.CREDIT).isEmpty()) {
            return;
        }
        String[][] defaults = {
                {Transaction.DEBIT, "Food", "food"},
                {Transaction.DEBIT, "Groceries", "cart"},
                {Transaction.DEBIT, "Transport", "car"},
                {Transaction.DEBIT, "Shopping", "bag"},
                {Transaction.DEBIT, "Bills & Utilities", "bolt"},
                {Transaction.DEBIT, "Entertainment", "movie"},
                {Transaction.DEBIT, "Education", "school"},
                {Transaction.DEBIT, "Health", "health"},
                {Transaction.CREDIT, "Salary", "work"},
                {Transaction.CREDIT, "Freelance", "laptop"},
                {Transaction.CREDIT, "Gift", "gift"},
                {Transaction.CREDIT, "Investments", "trending"}
        };
        long time = now();
        for (String[] item : defaults) {
            String key = item[1].toLowerCase(Locale.ROOT).replaceAll("[^a-z]", "");
            Category category = new Category("default_" + item[0].toLowerCase(Locale.ROOT) + "_" + key, item[1], item[0], item[2]);
            category.createdAt = time;
            category.updatedAt = time;
            write(DatabaseHelper.CATEGORIES, categoryValues(category), true);
        }
        DataChangeNotifier.notifyChanged();
    }

    private static Transaction readTransaction(Cursor c) {
        Transaction t = new Transaction();
        t.id = str(c, "id");
        t.type = str(c, "type");
        t.amount = dbl(c, "amount");
        t.categoryId = str(c, "category_id");
        t.categoryName = str(c, "category_name");
        t.categoryIcon = str(c, "category_icon");
        t.accountName = str(c, "account_name");
        t.description = str(c, "description");
        t.date = lng(c, "date");
        t.createdAt = lng(c, "created_at");
        t.updatedAt = lng(c, "updated_at");
        return t;
    }

    private static ContentValues transactionValues(Transaction t, boolean deleted) {
        ContentValues values = new ContentValues();
        values.put("id", t.id);
        values.put("type", t.type);
        values.put("amount", t.amount);
        values.put("category_id", t.categoryId);
        values.put("account_name", t.accountName);
        values.put("description", t.description);
        values.put("date", t.date);
        values.put("created_at", t.createdAt);
        values.put("updated_at", t.updatedAt);
        values.put("deleted", deleted ? 1L : 0L);
        return values;
    }

    private List<Transaction> queryTransactions(String sql, String... args) {
        List<Transaction> list = new ArrayList<>();
        try (Cursor c = db().rawQuery(sql, args)) {
            while (c.moveToNext()) {
                list.add(readTransaction(c));
            }
        }
        return list;
    }

    public List<Transaction> getTransactions(String type) {
        String order = " ORDER BY t.date DESC, t.created_at DESC";
        if (type == null) {
            return queryTransactions(TX_SELECT + order, uid());
        }
        return queryTransactions(TX_SELECT + " AND t.type = ?" + order, uid(), type);
    }

    public List<Transaction> getRecentTransactions(int limit) {
        return queryTransactions(TX_SELECT + " ORDER BY t.date DESC, t.created_at DESC LIMIT " + limit, uid());
    }

    public Transaction getTransaction(String id) {
        List<Transaction> list = queryTransactions(TX_SELECT + " AND t.id = ?", uid(), id);
        return list.isEmpty() ? null : list.get(0);
    }

    public void saveTransaction(Transaction t) {
        Transaction previous = t.id == null ? null : getTransaction(t.id);
        long time = now();
        if (t.id == null) {
            t.id = UUID.randomUUID().toString();
            t.createdAt = time;
        }
        t.updatedAt = time;
        write(DatabaseHelper.TRANSACTIONS, transactionValues(t, false), true);
        afterChange(DateUtil.monthOf(t.date), previous == null ? null : DateUtil.monthOf(previous.date));
    }

    public void deleteTransaction(Transaction t) {
        t.updatedAt = now();
        write(DatabaseHelper.TRANSACTIONS, transactionValues(t, true), true);
        afterChange(DateUtil.monthOf(t.date));
    }

    public double sum(String type, YearMonth month) {
        return scalar("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE user_id = ? AND deleted = 0 "
                        + "AND type = ? AND date BETWEEN ? AND ?", uid(), type,
                String.valueOf(DateUtil.monthStart(month)), String.valueOf(DateUtil.monthEnd(month)));
    }

    public double sumAll(String type) {
        return scalar("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE user_id = ? AND deleted = 0 AND type = ?",
                uid(), type);
    }

    public double spentInCategory(String categoryId, YearMonth month, String excludeTransactionId) {
        String sql = "SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE user_id = ? AND deleted = 0 "
                + "AND type = 'DEBIT' AND category_id = ? AND date BETWEEN ? AND ?";
        String start = String.valueOf(DateUtil.monthStart(month));
        String end = String.valueOf(DateUtil.monthEnd(month));
        if (excludeTransactionId == null) {
            return scalar(sql, uid(), categoryId, start, end);
        }
        return scalar(sql + " AND id != ?", uid(), categoryId, start, end, excludeTransactionId);
    }

    public List<CategoryTotal> expenseByCategory(YearMonth month) {
        List<CategoryTotal> list = new ArrayList<>();
        String sql = "SELECT t.category_id, c.name AS category_name, c.icon AS category_icon, SUM(t.amount) AS total "
                + "FROM transactions t LEFT JOIN categories c ON c.id = t.category_id AND c.user_id = t.user_id "
                + "WHERE t.user_id = ? AND t.deleted = 0 AND t.type = 'DEBIT' AND t.date BETWEEN ? AND ? "
                + "GROUP BY t.category_id ORDER BY total DESC";
        try (Cursor c = db().rawQuery(sql, new String[]{uid(), String.valueOf(DateUtil.monthStart(month)),
                String.valueOf(DateUtil.monthEnd(month))})) {
            while (c.moveToNext()) {
                CategoryTotal total = new CategoryTotal();
                total.categoryId = str(c, "category_id");
                total.name = str(c, "category_name");
                total.icon = str(c, "category_icon");
                total.amount = dbl(c, "total");
                list.add(total);
            }
        }
        return list;
    }

    public double[] monthlyExpenses(YearMonth lastMonth, int count) {
        double[] totals = new double[count];
        for (int i = 0; i < count; i++) {
            YearMonth month = lastMonth.minusMonths(count - 1 - i);
            totals[i] = sum(Transaction.DEBIT, month);
        }
        return totals;
    }

    public List<String> accountNames() {
        Set<String> names = new LinkedHashSet<>();
        UserProfile profile = getProfile();
        if (profile != null && profile.accountName != null && !profile.accountName.trim().isEmpty()) {
            names.add(profile.accountName.trim());
        }
        try (Cursor c = db().rawQuery("SELECT DISTINCT account_name FROM transactions WHERE user_id = ? AND deleted = 0 "
                + "AND account_name IS NOT NULL AND account_name != ''", new String[]{uid()})) {
            while (c.moveToNext()) {
                names.add(c.getString(0));
            }
        }
        if (names.isEmpty()) {
            names.add("Cash");
        }
        return new ArrayList<>(names);
    }

    private static Budget readBudget(Cursor c) {
        Budget b = new Budget();
        b.id = str(c, "id");
        b.categoryId = str(c, "category_id");
        b.categoryName = str(c, "category_name");
        b.categoryIcon = str(c, "category_icon");
        b.month = (int) lng(c, "month");
        b.year = (int) lng(c, "year");
        b.amount = dbl(c, "amount");
        b.spent = dbl(c, "spent");
        b.createdAt = lng(c, "created_at");
        b.updatedAt = lng(c, "updated_at");
        return b;
    }

    private static ContentValues budgetValues(Budget b, boolean deleted) {
        ContentValues values = new ContentValues();
        values.put("id", b.id);
        values.put("category_id", b.categoryId);
        values.put("month", (long) b.month);
        values.put("year", (long) b.year);
        values.put("amount", b.amount);
        values.put("created_at", b.createdAt);
        values.put("updated_at", b.updatedAt);
        values.put("deleted", deleted ? 1L : 0L);
        return values;
    }

    private List<Budget> queryBudgets(YearMonth month, String extraWhere, String... extraArgs) {
        List<Budget> list = new ArrayList<>();
        List<String> args = new ArrayList<>();
        args.add(String.valueOf(DateUtil.monthStart(month)));
        args.add(String.valueOf(DateUtil.monthEnd(month)));
        args.add(uid());
        args.add(String.valueOf(month.getMonthValue()));
        args.add(String.valueOf(month.getYear()));
        Collections.addAll(args, extraArgs);
        String sql = BUDGET_SELECT + extraWhere + " ORDER BY c.name COLLATE NOCASE";
        try (Cursor c = db().rawQuery(sql, args.toArray(new String[0]))) {
            while (c.moveToNext()) {
                list.add(readBudget(c));
            }
        }
        return list;
    }

    public List<Budget> getBudgets(YearMonth month) {
        return queryBudgets(month, "");
    }

    public Budget getBudget(String categoryId, YearMonth month) {
        List<Budget> list = queryBudgets(month, " AND b.category_id = ?", categoryId);
        return list.isEmpty() ? null : list.get(0);
    }

    public double totalBudget(YearMonth month) {
        return scalar("SELECT COALESCE(SUM(amount), 0) FROM budgets WHERE user_id = ? AND deleted = 0 AND month = ? AND year = ?",
                uid(), String.valueOf(month.getMonthValue()), String.valueOf(month.getYear()));
    }

    public int budgetCount(YearMonth month) {
        return (int) scalar("SELECT COUNT(*) FROM budgets WHERE user_id = ? AND deleted = 0 AND month = ? AND year = ?",
                uid(), String.valueOf(month.getMonthValue()), String.valueOf(month.getYear()));
    }

    public void saveBudget(Budget budget, Budget previous) {
        long time = now();
        budget.id = Budget.makeId(budget.categoryId, budget.month, budget.year);
        if (previous != null && previous.createdAt > 0) {
            budget.createdAt = previous.createdAt;
        } else if (budget.createdAt == 0) {
            budget.createdAt = time;
        }
        budget.updatedAt = time;
        write(DatabaseHelper.BUDGETS, budgetValues(budget, false), true);
        YearMonth previousMonth = null;
        if (previous != null && previous.id != null && !previous.id.equals(budget.id)) {
            previous.updatedAt = time;
            write(DatabaseHelper.BUDGETS, budgetValues(previous, true), true);
            previousMonth = previous.yearMonth();
        }
        afterChange(budget.yearMonth(), previousMonth);
    }

    public void deleteBudget(Budget budget) {
        budget.updatedAt = now();
        write(DatabaseHelper.BUDGETS, budgetValues(budget, true), true);
        afterChange(budget.yearMonth());
    }

    private static AppNotification readNotification(Cursor c) {
        AppNotification n = new AppNotification();
        n.id = str(c, "id");
        n.type = str(c, "type");
        n.title = str(c, "title");
        n.message = str(c, "message");
        n.categoryId = str(c, "category_id");
        n.read = lng(c, "is_read") == 1L;
        n.createdAt = lng(c, "created_at");
        n.updatedAt = lng(c, "updated_at");
        return n;
    }

    private static ContentValues notificationValues(AppNotification n, boolean deleted) {
        ContentValues values = new ContentValues();
        values.put("id", n.id);
        values.put("type", n.type);
        values.put("title", n.title);
        values.put("message", n.message);
        values.put("category_id", n.categoryId);
        values.put("is_read", n.read ? 1L : 0L);
        values.put("created_at", n.createdAt);
        values.put("updated_at", n.updatedAt);
        values.put("deleted", deleted ? 1L : 0L);
        return values;
    }

    public List<AppNotification> getNotifications() {
        List<AppNotification> list = new ArrayList<>();
        try (Cursor c = db().query(DatabaseHelper.NOTIFICATIONS, null, "user_id = ? AND deleted = 0",
                new String[]{uid()}, null, null, "created_at DESC")) {
            while (c.moveToNext()) {
                list.add(readNotification(c));
            }
        }
        return list;
    }

    public int unreadCount() {
        return (int) scalar("SELECT COUNT(*) FROM notifications WHERE user_id = ? AND deleted = 0 AND is_read = 0", uid());
    }

    boolean notificationExists(String id) {
        try (Cursor c = db().rawQuery("SELECT 1 FROM notifications WHERE user_id = ? AND id = ? LIMIT 1",
                new String[]{uid(), id})) {
            return c.moveToFirst();
        }
    }

    void insertNotification(AppNotification notification) {
        long time = now();
        notification.createdAt = time;
        notification.updatedAt = time;
        write(DatabaseHelper.NOTIFICATIONS, notificationValues(notification, false), true);
    }

    public void markRead(AppNotification notification) {
        notification.read = true;
        notification.updatedAt = now();
        write(DatabaseHelper.NOTIFICATIONS, notificationValues(notification, false), true);
        DataChangeNotifier.notifyChanged();
    }

    public void deleteNotification(AppNotification notification) {
        notification.updatedAt = now();
        write(DatabaseHelper.NOTIFICATIONS, notificationValues(notification, true), true);
        DataChangeNotifier.notifyChanged();
    }

    public void markAllRead() {
        long time = now();
        runInTransaction(() -> {
            for (AppNotification n : getNotifications()) {
                if (!n.read) {
                    n.read = true;
                    n.updatedAt = time;
                    write(DatabaseHelper.NOTIFICATIONS, notificationValues(n, false), true);
                }
            }
        });
        DataChangeNotifier.notifyChanged();
    }

    public void clearNotifications() {
        long time = now();
        runInTransaction(() -> {
            for (AppNotification n : getNotifications()) {
                n.updatedAt = time;
                write(DatabaseHelper.NOTIFICATIONS, notificationValues(n, true), true);
            }
        });
        DataChangeNotifier.notifyChanged();
    }
}
