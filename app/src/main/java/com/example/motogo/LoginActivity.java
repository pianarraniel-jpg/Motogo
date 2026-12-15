package com.example.motogo;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.data.SupabaseClient;
import com.example.motogo.model.UserProfile;

import java.util.HashMap;
import java.util.Map;

/**
 * Login screen backed by Supabase Auth (Email/Password + Google OAuth) and Register.
 */
public class LoginActivity extends BaseActivity {

    private EditText etEmail;
    private EditText etPassword;
    private Button btnLogin;
    private Button btnGoogleLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        applyInsets(R.id.root);

        MotoGoRepository.init(this);

        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        btnLogin = findViewById(R.id.btnLogin);
        btnGoogleLogin = findViewById(R.id.btnGoogleLogin);
        TextView btnGoRegister = findViewById(R.id.btnGoRegister);

        btnLogin.setOnClickListener(view -> signInWithEmail());
        btnGoogleLogin.setOnClickListener(view -> startGoogleOAuth());
        btnGoRegister.setOnClickListener(view ->
                startActivity(new Intent(this, RegisterActivity.class)));

        if (!handleOAuthCallback(getIntent()) && SupabaseClient.hasSession()) {
            setBusy(true);
            MotoGoRepository.restoreSession(new MotoGoRepository.Callback<UserProfile>() {
                @Override
                public void onSuccess(UserProfile profile) {
                    setBusy(false);
                    openRoleHome(profile);
                }

                @Override
                public void onError(String message) {
                    setBusy(false);
                }
            });
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleOAuthCallback(intent);
    }

    private void signInWithEmail() {
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Please enter your username/email and password.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        setBusy(true);
        MotoGoRepository.signInWithEmail(email, password,
                new MotoGoRepository.Callback<UserProfile>() {
                    @Override
                    public void onSuccess(UserProfile profile) {
                        setBusy(false);
                        openRoleHome(profile);
                    }

                    @Override
                    public void onError(String message) {
                        setBusy(false);
                        Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void startGoogleOAuth() {
        if (!SupabaseClient.isConfigured()) {
            Toast.makeText(this, "Supabase URL/Key not configured in .env.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        Intent browserIntent = new Intent(Intent.ACTION_VIEW,
                Uri.parse(MotoGoRepository.getGoogleOAuthUrl()));
        try {
            startActivity(browserIntent);
        } catch (Exception e) {
            Toast.makeText(this, "Unable to open browser for Google sign-in.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    /** Handles motogo://auth/callback#access_token=...&refresh_token=... from Supabase OAuth. */
    private boolean handleOAuthCallback(Intent intent) {
        if (intent == null || intent.getData() == null) {
            return false;
        }
        Uri data = intent.getData();
        if (!"motogo".equalsIgnoreCase(data.getScheme())) {
            return false;
        }

        Map<String, String> params = parseParams(data.getFragment());
        if (params.isEmpty()) {
            params = parseParams(data.getEncodedQuery());
        }

        String error = params.get("error_description");
        if (error != null && !error.isEmpty()) {
            Toast.makeText(this, Uri.decode(error), Toast.LENGTH_LONG).show();
            return true;
        }

        String accessToken = params.get("access_token");
        String refreshToken = params.get("refresh_token");
        if (accessToken == null || accessToken.isEmpty()) {
            return false;
        }

        setBusy(true);
        MotoGoRepository.completeOAuthSignIn(accessToken, refreshToken == null ? "" : refreshToken,
                new MotoGoRepository.Callback<UserProfile>() {
                    @Override
                    public void onSuccess(UserProfile profile) {
                        setBusy(false);
                        openRoleHome(profile);
                    }

                    @Override
                    public void onError(String message) {
                        setBusy(false);
                        Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
        return true;
    }

    private static Map<String, String> parseParams(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) {
            return map;
        }
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0) {
                map.put(pair.substring(0, eq), pair.substring(eq + 1));
            }
        }
        return map;
    }

    private void setBusy(boolean busy) {
        btnLogin.setEnabled(!busy);
        btnGoogleLogin.setEnabled(!busy);
        btnLogin.setText(busy ? "Signing in..." : getString(R.string.login));
    }

    private void openRoleHome(UserProfile profile) {
        Toast.makeText(this, "Welcome to MotoGo, " + profile.name + "!",
                Toast.LENGTH_SHORT).show();

        Intent next;
        if (UserProfile.ROLE_SHOP_OWNER.equals(profile.role)) {
            next = new Intent(this, ShopOwnerActivity.class);
        } else if (UserProfile.ROLE_ADMIN.equals(profile.role)) {
            next = new Intent(this, AdminActivity.class);
        } else {
            next = new Intent(this, CustomerHomeActivity.class);
        }
        next.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(next);
    }
}
