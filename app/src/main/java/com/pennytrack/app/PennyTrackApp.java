package com.pennytrack.app;

import android.app.Application;
import android.util.Log;

import com.google.firebase.database.FirebaseDatabase;

public class PennyTrackApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            FirebaseDatabase.getInstance().setPersistenceEnabled(true);
        } catch (Exception e) {
            Log.e("PennyTrackApp", "Realtime Database could not be initialised", e);
        }
    }
}
