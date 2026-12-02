package com.pennytrack.app.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "pennytrack.db";
    private static final int DB_VERSION = 1;

    public static final String USERS = "users";
    public static final String CATEGORIES = "categories";
    public static final String TRANSACTIONS = "transactions";
    public static final String BUDGETS = "budgets";
    public static final String NOTIFICATIONS = "notifications";

    public static final String TEXT = "TEXT";
    public static final String INTEGER = "INTEGER";
    public static final String REAL = "REAL";

    static final String[][] USER_COLUMNS = {
            {"id", TEXT}, {"name", TEXT}, {"email", TEXT}, {"gender", TEXT}, {"age", INTEGER},
            {"account_name", TEXT}, {"created_at", INTEGER}, {"updated_at", INTEGER}, {"deleted", INTEGER}
    };

    static final String[][] CATEGORY_COLUMNS = {
            {"id", TEXT}, {"name", TEXT}, {"type", TEXT}, {"icon", TEXT}, {"budget", REAL},
            {"created_at", INTEGER}, {"updated_at", INTEGER}, {"deleted", INTEGER}
    };

    static final String[][] TRANSACTION_COLUMNS = {
            {"id", TEXT}, {"type", TEXT}, {"amount", REAL}, {"category_id", TEXT},
            {"account_name", TEXT}, {"description", TEXT}, {"date", INTEGER},
            {"created_at", INTEGER}, {"updated_at", INTEGER}, {"deleted", INTEGER}
    };

    static final String[][] BUDGET_COLUMNS = {
            {"id", TEXT}, {"category_id", TEXT}, {"month", INTEGER}, {"year", INTEGER}, {"amount", REAL},
            {"created_at", INTEGER}, {"updated_at", INTEGER}, {"deleted", INTEGER}
    };

    static final String[][] NOTIFICATION_COLUMNS = {
            {"id", TEXT}, {"type", TEXT}, {"title", TEXT}, {"message", TEXT}, {"category_id", TEXT},
            {"is_read", INTEGER}, {"created_at", INTEGER}, {"updated_at", INTEGER}, {"deleted", INTEGER}
    };

    static final Map<String, String[][]> TABLES;

    static {
        Map<String, String[][]> tables = new LinkedHashMap<>();
        tables.put(USERS, USER_COLUMNS);
        tables.put(CATEGORIES, CATEGORY_COLUMNS);
        tables.put(TRANSACTIONS, TRANSACTION_COLUMNS);
        tables.put(BUDGETS, BUDGET_COLUMNS);
        tables.put(NOTIFICATIONS, NOTIFICATION_COLUMNS);
        TABLES = Collections.unmodifiableMap(tables);
    }

    private static DatabaseHelper instance;

    public static synchronized DatabaseHelper getInstance(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance;
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        for (Map.Entry<String, String[][]> entry : TABLES.entrySet()) {
            db.execSQL(createStatement(entry.getKey(), entry.getValue()));
        }
        db.execSQL("CREATE INDEX idx_transactions_lookup ON transactions(user_id, type, date)");
        db.execSQL("CREATE INDEX idx_categories_lookup ON categories(user_id, type)");
        db.execSQL("CREATE INDEX idx_budgets_lookup ON budgets(user_id, year, month)");
        db.execSQL("CREATE INDEX idx_notifications_lookup ON notifications(user_id, created_at)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        for (String table : TABLES.keySet()) {
            db.execSQL("DROP TABLE IF EXISTS " + table);
        }
        onCreate(db);
    }

    private static String createStatement(String table, String[][] columns) {
        StringBuilder sql = new StringBuilder("CREATE TABLE ").append(table).append(" (");
        for (String[] column : columns) {
            sql.append(column[0]).append(' ').append(column[1]);
            if ("deleted".equals(column[0])) {
                sql.append(" NOT NULL DEFAULT 0");
            }
            sql.append(", ");
        }
        sql.append("user_id TEXT NOT NULL, PRIMARY KEY (id, user_id))");
        return sql.toString();
    }
}
