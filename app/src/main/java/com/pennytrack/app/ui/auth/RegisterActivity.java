package com.pennytrack.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.pennytrack.app.R;
import com.pennytrack.app.data.FinanceRepository;
import com.pennytrack.app.data.model.UserProfile;
import com.pennytrack.app.ui.MainActivity;

public class RegisterActivity extends AppCompatActivity {

    private static final int MIN_PASSWORD = 6;
    private static final int MIN_AGE = 10;
    private static final int MAX_AGE = 120;

    private FirebaseAuth auth;
    private TextInputLayout tilName;
    private TextInputLayout tilEmail;
    private TextInputLayout tilPassword;
    private TextInputLayout tilConfirm;
    private TextInputLayout tilAge;
    private TextInputLayout tilAccount;
    private TextInputEditText etName;
    private TextInputEditText etEmail;
    private TextInputEditText etPassword;
    private TextInputEditText etConfirm;
    private TextInputEditText etAge;
    private TextInputEditText etAccount;
    private RadioGroup rgGender;
    private TextView tvGenderError;
    private MaterialButton btnRegister;
    private ProgressBar progress;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        auth = FirebaseAuth.getInstance();

        tilName = findViewById(R.id.tilName);
        tilEmail = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        tilConfirm = findViewById(R.id.tilConfirm);
        tilAge = findViewById(R.id.tilAge);
        tilAccount = findViewById(R.id.tilAccount);
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirm = findViewById(R.id.etConfirm);
        etAge = findViewById(R.id.etAge);
        etAccount = findViewById(R.id.etAccount);
        rgGender = findViewById(R.id.rgGender);
        tvGenderError = findViewById(R.id.tvGenderError);
        btnRegister = findViewById(R.id.btnRegister);
        progress = findViewById(R.id.progress);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.tvLogin).setOnClickListener(v -> finish());
        rgGender.setOnCheckedChangeListener((group, checkedId) -> tvGenderError.setVisibility(View.GONE));
        btnRegister.setOnClickListener(v -> attemptRegister());
    }

    private static String value(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString().trim();
    }

    private static boolean isFullName(String name) {
        String[] parts = name.split(" ");
        if (parts.length < 2) {
            return false;
        }
        for (String part : parts) {
            if (!part.matches("[\\p{L}.'-]+")) {
                return false;
            }
        }
        return true;
    }

    private String selectedGender() {
        int checked = rgGender.getCheckedRadioButtonId();
        if (checked == R.id.rbMale) {
            return getString(R.string.gender_male);
        }
        if (checked == R.id.rbFemale) {
            return getString(R.string.gender_female);
        }
        if (checked == R.id.rbOther) {
            return getString(R.string.gender_other);
        }
        return null;
    }

    private void attemptRegister() {
        String name = value(etName).replaceAll("\\s+", " ");
        String email = value(etEmail);
        String password = etPassword.getText() == null ? "" : etPassword.getText().toString();
        String confirm = etConfirm.getText() == null ? "" : etConfirm.getText().toString();
        String ageText = value(etAge);
        String account = value(etAccount);
        String gender = selectedGender();

        for (TextInputLayout layout : new TextInputLayout[]{tilName, tilEmail, tilPassword, tilConfirm, tilAge, tilAccount}) {
            layout.setError(null);
        }

        boolean valid = true;
        if (!isFullName(name)) {
            tilName.setError(getString(R.string.error_name));
            valid = false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError(getString(R.string.error_email));
            valid = false;
        }
        if (password.length() < MIN_PASSWORD) {
            tilPassword.setError(getString(R.string.error_password_length, MIN_PASSWORD));
            valid = false;
        }
        if (!password.equals(confirm)) {
            tilConfirm.setError(getString(R.string.error_password_match));
            valid = false;
        }
        if (gender == null) {
            tvGenderError.setVisibility(View.VISIBLE);
            valid = false;
        }
        int age = 0;
        try {
            age = Integer.parseInt(ageText);
        } catch (NumberFormatException ignored) {
            age = 0;
        }
        if (age < MIN_AGE || age > MAX_AGE) {
            tilAge.setError(getString(R.string.error_age, MIN_AGE, MAX_AGE));
            valid = false;
        }
        if (account.isEmpty()) {
            tilAccount.setError(getString(R.string.error_account_name));
            valid = false;
        }
        if (!valid) {
            return;
        }

        int finalAge = age;
        setLoading(true);
        auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
            if (!task.isSuccessful()) {
                setLoading(false);
                Exception error = task.getException();
                if (error instanceof FirebaseAuthUserCollisionException) {
                    tilEmail.setError(getString(R.string.error_email_taken));
                } else if (error instanceof FirebaseAuthWeakPasswordException) {
                    tilPassword.setError(getString(R.string.error_password_weak));
                } else if (error instanceof FirebaseNetworkException) {
                    Toast.makeText(this, R.string.error_network, Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, error == null ? getString(R.string.error_generic) : error.getMessage(),
                            Toast.LENGTH_LONG).show();
                }
                return;
            }
            FirebaseUser user = auth.getCurrentUser();
            if (user == null) {
                setLoading(false);
                return;
            }
            user.updateProfile(new UserProfileChangeRequest.Builder().setDisplayName(name).build());

            UserProfile profile = new UserProfile();
            profile.id = user.getUid();
            profile.name = name;
            profile.email = email;
            profile.gender = gender;
            profile.age = finalAge;
            profile.accountName = account;

            FinanceRepository repository = FinanceRepository.get(this);
            repository.saveProfile(profile);
            repository.seedDefaultCategories();

            Toast.makeText(this, getString(R.string.register_welcome, name), Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
        });
    }

    private void setLoading(boolean loading) {
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnRegister.setEnabled(!loading);
    }
}
