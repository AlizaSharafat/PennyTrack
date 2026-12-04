package com.pennytrack.app.data;

import android.content.ContentValues;
import android.util.Log;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.Map;

public class CloudSync {

    public interface Callback {
        void onComplete(boolean success, String message);
    }

    private static final String TAG = "CloudSync";
    private static final String ROOT = "users";
    private static final String PROFILE = "profile";

    private DatabaseReference userRef() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return null;
        }
        try {
            return FirebaseDatabase.getInstance().getReference(ROOT).child(user.getUid());
        } catch (Exception e) {
            Log.e(TAG, "Realtime Database is not configured", e);
            return null;
        }
    }

    void push(String table, ContentValues values) {
        DatabaseReference ref = userRef();
        String[][] columns = DatabaseHelper.TABLES.get(table);
        if (ref == null || columns == null) {
            return;
        }
        Map<String, Object> data = toMap(columns, values);
        if (DatabaseHelper.USERS.equals(table)) {
            ref.child(PROFILE).setValue(data);
        } else {
            ref.child(table).child(values.getAsString("id")).setValue(data);
        }
    }

    void syncAll(FinanceRepository repository, Callback callback) {
        DatabaseReference ref = userRef();
        if (ref == null) {
            callback.onComplete(false, "Cloud sync is not available");
            return;
        }
        ref.get().addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                String message = task.getException() == null ? "Could not reach the server" : task.getException().getMessage();
                callback.onComplete(false, message);
                return;
            }
            DataSnapshot snapshot = task.getResult();
            Map<String, Object> uploads = new HashMap<>();
            repository.runInTransaction(() -> {
                for (Map.Entry<String, String[][]> entry : DatabaseHelper.TABLES.entrySet()) {
                    mergeTable(repository, snapshot, entry.getKey(), entry.getValue(), uploads);
                }
            });
            if (!uploads.isEmpty()) {
                ref.updateChildren(uploads);
            }
            callback.onComplete(true, null);
        });
    }

    private void mergeTable(FinanceRepository repository, DataSnapshot snapshot, String table,
                            String[][] columns, Map<String, Object> uploads) {
        Map<String, ContentValues> localRows = repository.readRows(table);
        if (DatabaseHelper.USERS.equals(table)) {
            String uid = repository.uid();
            DataSnapshot node = snapshot.child(PROFILE);
            ContentValues remote = node.exists() ? fromSnapshot(node, columns, uid) : null;
            mergeRow(repository, table, columns, remote, localRows.get(uid), PROFILE, uploads);
            return;
        }
        for (DataSnapshot child : snapshot.child(table).getChildren()) {
            ContentValues remote = fromSnapshot(child, columns, child.getKey());
            String id = remote.getAsString("id");
            mergeRow(repository, table, columns, remote, localRows.remove(id), table + "/" + id, uploads);
        }
        for (ContentValues local : localRows.values()) {
            uploads.put(table + "/" + local.getAsString("id"), toMap(columns, local));
        }
    }

    private void mergeRow(FinanceRepository repository, String table, String[][] columns,
                          ContentValues remote, ContentValues local, String path, Map<String, Object> uploads) {
        if (remote == null && local == null) {
            return;
        }
        if (remote == null) {
            uploads.put(path, toMap(columns, local));
            return;
        }
        if (local == null) {
            repository.writeLocal(table, remote);
            return;
        }
        long remoteTime = longValue(remote, "updated_at");
        long localTime = longValue(local, "updated_at");
        if (remoteTime > localTime) {
            repository.writeLocal(table, remote);
        } else if (localTime > remoteTime) {
            uploads.put(path, toMap(columns, local));
        }
    }

    private static long longValue(ContentValues values, String key) {
        Long value = values.getAsLong(key);
        return value == null ? 0L : value;
    }

    private static Map<String, Object> toMap(String[][] columns, ContentValues values) {
        Map<String, Object> map = new HashMap<>();
        for (String[] column : columns) {
            String name = column[0];
            if (!values.containsKey(name) || values.get(name) == null) {
                continue;
            }
            switch (column[1]) {
                case DatabaseHelper.INTEGER:
                    map.put(name, values.getAsLong(name));
                    break;
                case DatabaseHelper.REAL:
                    map.put(name, values.getAsDouble(name));
                    break;
                default:
                    map.put(name, values.getAsString(name));
                    break;
            }
        }
        return map;
    }

    private static ContentValues fromSnapshot(DataSnapshot node, String[][] columns, String fallbackId) {
        ContentValues values = new ContentValues();
        for (String[] column : columns) {
            String name = column[0];
            Object raw = node.child(name).getValue();
            if (raw == null) {
                continue;
            }
            switch (column[1]) {
                case DatabaseHelper.INTEGER:
                    values.put(name, toNumber(raw).longValue());
                    break;
                case DatabaseHelper.REAL:
                    values.put(name, toNumber(raw).doubleValue());
                    break;
                default:
                    values.put(name, String.valueOf(raw));
                    break;
            }
        }
        if (values.getAsString("id") == null) {
            values.put("id", fallbackId);
        }
        if (values.getAsLong("deleted") == null) {
            values.put("deleted", 0L);
        }
        return values;
    }

    private static Number toNumber(Object raw) {
        if (raw instanceof Number) {
            return (Number) raw;
        }
        if (raw instanceof Boolean) {
            return ((Boolean) raw) ? 1 : 0;
        }
        try {
            return Double.parseDouble(String.valueOf(raw));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
