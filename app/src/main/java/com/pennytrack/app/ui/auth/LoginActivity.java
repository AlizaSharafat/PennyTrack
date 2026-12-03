package com.pennytrack.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.FirebaseNetworkException;
import com.pennytrack.app.R;
import com.pennytrack.app.data.FinanceRepository;
import com.pennytrack.app.ui.MainActivity;
import com.pennytrack.app.ui.dialogs.InputDialog;

import java.util.concurrent.atomic.AtomicBoolean;

public class LoginActivity extends AppCompatActivity {

    private static final long SYNC_TIMEOUT_MS = 12_000L;

    private FirebaseAuth auth;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private MaterialButton btnLogin;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        auth = FirebaseAuth.getInstance();
        if (auth.getCurrentUser() != null) {
            openMain();
            return;
        }
        setContentView(R.layout.activity_login);

        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        progress = findViewById(R.id.progress);

        btnLogin.setOnClickListener(v -> attemptLogin());
        findViewById(R.id.tvRegister).setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
        findViewById(R.id.tvForgot).setOnClickListener(v -> showResetDialog());
    }

    private String text(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private void attemptLogin() {
        String email = text(etEmail);
        String password = field(etPassword);
        tilEmail.setError(null);
        tilPassword.setError(null);

        boolean valid = true;
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.error_email));
            valid = false;
        }
        if (password.isEmpty()) {
            tilPassword.setError(getString(R.string.error_password_required));
            valid = false;
        }
        if (!valid) {
            return;
        }

        setLoading(true);
        auth.signInWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) {
                syncThenOpenMain();
            } else {
                setLoading(false);
                Exception error = task.getException();
                if (error instanceof FirebaseAuthInvalidUserException
                        || error instanceof FirebaseAuthInvalidCredentialsException) {
                    tilPassword.setError(getString(R.string.error_login_failed));
                } else if (error instanceof FirebaseNetworkException) {
                    Toast.makeText(this, R.string.error_network, Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, error == null ? getString(R.string.error_generic) : error.getMessage(),
                            Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private String field(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }

    private void syncThenOpenMain() {
        AtomicBoolean done = new AtomicBoolean(false);
        Handler handler = new Handler(Looper.getMainLooper());
        Runnable timeout = () -> {
            if (done.compareAndSet(false, true)) {
                openMain();
            }
        };
        handler.postDelayed(timeout, SYNC_TIMEOUT_MS);
        FinanceRepository.get(this).syncWithCloud((success, message) -> {
            if (done.compareAndSet(false, true)) {
                handler.removeCallbacks(timeout);
                if (!success) {
                    Toast.makeText(this, R.string.sync_offline_notice, Toast.LENGTH_LONG).show();
                }
                openMain();
            }
        });
    }

    private void showResetDialog() {
        InputDialog.show(this,
                getString(R.string.reset_title),
                getString(R.string.reset_message),
                getString(R.string.hint_email),
                text(etEmail),
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS,
                getString(R.string.reset_send),
                value -> Patterns.EMAIL_ADDRESS.matcher(value).matches() ? null : getString(R.string.error_email),
                email -> auth.sendPasswordResetEmail(email).addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        Toast.makeText(this, getString(R.string.reset_sent, email), Toast.LENGTH_LONG).show();
                    } else {
                        Exception error = task.getException();
                        Toast.makeText(this, error == null ? getString(R.string.error_generic) : error.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                }));
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLogin.setEnabled(!loading);
        etEmail.setEnabled(!loading);
        etPassword.setEnabled(!loading);
    }

    private void openMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
