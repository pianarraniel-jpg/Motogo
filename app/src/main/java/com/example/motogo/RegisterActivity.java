package com.example.motogo;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.UserProfile;

/**
 * Registration screen creating Customer or Shop Owner accounts in Supabase Auth.
 */
public class RegisterActivity extends BaseActivity {

    private String selectedRole = UserProfile.ROLE_CUSTOMER;

    private TextView chipRoleCustomer;
    private TextView chipRoleShopOwner;
    private EditText etFullName;
    private EditText etRegEmail;
    private EditText etRegPhone;
    private EditText etShopName;
    private EditText etRegPassword;
    private EditText etRegConfirmPassword;
    private Button btnCreateAccount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        applyInsets(R.id.root);

        MotoGoRepository.init(this);

        chipRoleCustomer = findViewById(R.id.chipRoleCustomer);
        chipRoleShopOwner = findViewById(R.id.chipRoleShopOwner);
        etFullName = findViewById(R.id.etFullName);
        etRegEmail = findViewById(R.id.etRegEmail);
        etRegPhone = findViewById(R.id.etRegPhone);
        etShopName = findViewById(R.id.etShopName);
        etRegPassword = findViewById(R.id.etRegPassword);
        etRegConfirmPassword = findViewById(R.id.etRegConfirmPassword);
        btnCreateAccount = findViewById(R.id.btnCreateAccount);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnBackToLogin).setOnClickListener(v -> finish());

        chipRoleCustomer.setOnClickListener(v -> selectRole(UserProfile.ROLE_CUSTOMER));
        chipRoleShopOwner.setOnClickListener(v -> selectRole(UserProfile.ROLE_SHOP_OWNER));

        btnCreateAccount.setOnClickListener(v -> submitRegistration());

        updateRoleChips();
    }

    private void selectRole(String role) {
        selectedRole = role;
        updateRoleChips();
    }

    private void updateRoleChips() {
        boolean isShop = UserProfile.ROLE_SHOP_OWNER.equals(selectedRole);
        styleChip(chipRoleCustomer, !isShop);
        styleChip(chipRoleShopOwner, isShop);
        etShopName.setVisibility(isShop ? View.VISIBLE : View.GONE);
    }

    private void styleChip(TextView chip, boolean selected) {
        if (selected) {
            chip.setBackgroundResource(R.drawable.bg_pill_green);
            chip.setTextColor(ContextCompat.getColor(this, R.color.moto_green_dark));
        } else {
            chip.setBackgroundResource(R.drawable.bg_card);
            chip.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        }
    }

    private void submitRegistration() {
        String name = etFullName.getText().toString().trim();
        String email = etRegEmail.getText().toString().trim();
        String phone = etRegPhone.getText().toString().trim();
        String shopName = etShopName.getText().toString().trim();
        String password = etRegPassword.getText().toString();
        String confirm = etRegConfirmPassword.getText().toString();

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "Please fill in your name, username/email, and password.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        String normalizedIdentifier = MotoGoRepository.normalizeAuthIdentifier(email);
        if (normalizedIdentifier.length() < 3
                || (email.contains("@") && !email.contains("."))) {
            Toast.makeText(this, "Please enter a valid username (3+ chars) or email.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (UserProfile.ROLE_SHOP_OWNER.equals(selectedRole) && TextUtils.isEmpty(shopName)) {
            Toast.makeText(this, "Please enter your shop name.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.length() < 6) {
            Toast.makeText(this, "Password must be at least 6 characters.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (!password.equals(confirm)) {
            Toast.makeText(this, "Passwords do not match.", Toast.LENGTH_SHORT).show();
            return;
        }

        btnCreateAccount.setEnabled(false);
        btnCreateAccount.setText("Creating account...");

        MotoGoRepository.register(name, email, password, phone, selectedRole, shopName,
                new MotoGoRepository.Callback<MotoGoRepository.RegisterOutcome>() {
                    @Override
                    public void onSuccess(MotoGoRepository.RegisterOutcome outcome) {
                        btnCreateAccount.setEnabled(true);
                        btnCreateAccount.setText(R.string.create_account);

                        if (outcome.requiresEmailConfirmation || outcome.profile == null) {
                            Toast.makeText(RegisterActivity.this,
                                    "Account created! Turn OFF 'Confirm email' in Supabase Auth "
                                            + "to sign in immediately without email verification.",
                                    Toast.LENGTH_LONG).show();
                            finish();
                            return;
                        }

                        Toast.makeText(RegisterActivity.this,
                                "Account created! Welcome, " + outcome.profile.name + ".",
                                Toast.LENGTH_SHORT).show();
                        Intent intent = UserProfile.ROLE_SHOP_OWNER.equals(outcome.profile.role)
                                ? new Intent(RegisterActivity.this, ShopOwnerActivity.class)
                                : new Intent(RegisterActivity.this, CustomerHomeActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    }

                    @Override
                    public void onError(String message) {
                        btnCreateAccount.setEnabled(true);
                        btnCreateAccount.setText(R.string.create_account);
                        Toast.makeText(RegisterActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                });
    }
}
