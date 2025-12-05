package pt.ubi.pdm.security.ui;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import pt.ubi.pdm.security.api.AuthSession;
import pt.ubi.pdm.security.api.SupabaseAuthService;
import pt.ubi.pdm.security.auth.SessionManager;
import pt.ubi.pdm.security.databinding.ActivityLoginBinding;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private SupabaseAuthService authService;
    private SessionManager sessionManager;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        authService = new SupabaseAuthService();

        if (sessionManager.isLoggedIn()) {
            navigateToMain();
            return;
        }

        binding.btnLogin.setOnClickListener(v -> attemptLogin());
        binding.btnSignup.setOnClickListener(v -> attemptSignup());
        binding.txtRegisterLink.setOnClickListener(v -> attemptSignup());
    }

    private void attemptLogin() {
        String email = binding.edtEmail.getText() != null ? binding.edtEmail.getText().toString().trim() : "";
        String password = binding.edtPassword.getText() != null ? binding.edtPassword.getText().toString() : "";

        boolean valid = true;
        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.inputLayoutEmail.setError("Email invalido");
            valid = false;
        } else {
            binding.inputLayoutEmail.setError(null);
        }

        if (TextUtils.isEmpty(password)) {
            binding.inputLayoutPassword.setError("Password obrigatoria");
            valid = false;
        } else {
            binding.inputLayoutPassword.setError(null);
        }

        if (!valid) return;

        setLoading(true);
        authService.login(email, password, new SupabaseAuthService.AuthCallback() {
            @Override
            public void onSuccess(AuthSession session) {
                runOnUiThread(() -> {
                    setLoading(false);
                    sessionManager.saveSession(
                            session.getAccessToken(),
                            session.getRefreshToken(),
                            session.getUserId()
                    );
                    navigateToMain();
                });
            }

            @Override
            public void onError(Throwable t) {
                runOnUiThread(() -> {
                    setLoading(false);
                    String msg = t != null && t.getMessage() != null ? t.getMessage() : "Erro no login";
                    Toast.makeText(LoginActivity.this, msg, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void attemptSignup() {
        String email = binding.edtEmail.getText() != null ? binding.edtEmail.getText().toString().trim() : "";
        String password = binding.edtPassword.getText() != null ? binding.edtPassword.getText().toString() : "";

        boolean valid = true;
        if (TextUtils.isEmpty(email) || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.inputLayoutEmail.setError("Email invalido");
            valid = false;
        } else {
            binding.inputLayoutEmail.setError(null);
        }

        if (TextUtils.isEmpty(password)) {
            binding.inputLayoutPassword.setError("Password obrigatoria");
            valid = false;
        } else {
            binding.inputLayoutPassword.setError(null);
        }

        if (!valid) return;

        setLoading(true);
        authService.signup(email, password, new SupabaseAuthService.AuthCallback() {
            @Override
            public void onSuccess(AuthSession session) {
                runOnUiThread(() -> {
                    setLoading(false);
                    sessionManager.saveSession(
                            session.getAccessToken(),
                            session.getRefreshToken(),
                            session.getUserId()
                    );
                    navigateToMain();
                });
            }

            @Override
            public void onError(Throwable t) {
                runOnUiThread(() -> {
                    setLoading(false);
                    String msg = t != null && t.getMessage() != null ? t.getMessage() : "Erro no registo";
                    Toast.makeText(LoginActivity.this, msg, Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void setLoading(boolean loading) {
        binding.progress.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnLogin.setEnabled(!loading);
        binding.btnSignup.setEnabled(!loading);
        binding.inputLayoutEmail.setEnabled(!loading);
        binding.inputLayoutPassword.setEnabled(!loading);
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
}
