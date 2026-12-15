package com.example.motogo.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.motogo.BaseNavHostActivity;
import com.example.motogo.R;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.UserProfile;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;

/**
 * Editable profile component backed by Supabase public.profiles for Customer, Shop Owner, and Admin.
 */
public class ProfileFragment extends Fragment implements NavTabAware {

    private static final String ARG_NAV_TAB_INDEX = "arg_nav_tab_index";

    private TextView tvAvatarInitials;
    private TextView tvProfileName;
    private TextView tvProfileEmail;
    private TextView tvRoleChip;
    private TextView tvCodeChip;
    private TextView tvStat1Value;
    private TextView tvStat1Label;
    private TextView tvStat2Value;
    private TextView tvStat2Label;
    private EditText etProfileName;
    private EditText etProfilePhone;
    private EditText etProfileAddress;
    private TextView tvRoleDetailLabel;
    private EditText etRoleDetail;
    private TextView tvSignInMethod;
    private TextView tvMemberSince;
    private Button btnSaveProfile;

    public static ProfileFragment newInstance(int navTabIndex) {
        Bundle args = new Bundle();
        args.putInt(ARG_NAV_TAB_INDEX, navTabIndex);
        ProfileFragment fragment = new ProfileFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_profile, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvAvatarInitials = view.findViewById(R.id.tvAvatarInitials);
        tvProfileName = view.findViewById(R.id.tvProfileName);
        tvProfileEmail = view.findViewById(R.id.tvProfileEmail);
        tvRoleChip = view.findViewById(R.id.tvRoleChip);
        tvCodeChip = view.findViewById(R.id.tvCodeChip);
        tvStat1Value = view.findViewById(R.id.tvStat1Value);
        tvStat1Label = view.findViewById(R.id.tvStat1Label);
        tvStat2Value = view.findViewById(R.id.tvStat2Value);
        tvStat2Label = view.findViewById(R.id.tvStat2Label);
        etProfileName = view.findViewById(R.id.etProfileName);
        etProfilePhone = view.findViewById(R.id.etProfilePhone);
        etProfileAddress = view.findViewById(R.id.etProfileAddress);
        tvRoleDetailLabel = view.findViewById(R.id.tvRoleDetailLabel);
        etRoleDetail = view.findViewById(R.id.etRoleDetail);
        tvSignInMethod = view.findViewById(R.id.tvSignInMethod);
        tvMemberSince = view.findViewById(R.id.tvMemberSince);
        btnSaveProfile = view.findViewById(R.id.btnSaveProfile);
        Button btnLogoutProfile = view.findViewById(R.id.btnLogoutProfile);

        btnSaveProfile.setOnClickListener(v -> saveChanges());
        btnLogoutProfile.setOnClickListener(v -> {
            if (getActivity() instanceof BaseNavHostActivity) {
                ((BaseNavHostActivity) getActivity()).logout();
            }
        });

        bindProfile();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (tvProfileName != null) {
            bindProfile();
        }
    }

    private void bindProfile() {
        UserProfile profile = MotoGoRepository.currentProfile;
        if (profile == null) {
            tvAvatarInitials.setText("MG");
            tvProfileName.setText("Not signed in");
            tvProfileEmail.setText("");
            tvRoleChip.setText("Guest");
            tvCodeChip.setText("-");
            return;
        }

        tvAvatarInitials.setText(initials(profile.name));
        tvProfileName.setText(profile.name);
        tvProfileEmail.setText(profile.email);
        tvRoleChip.setText(profile.getRoleDisplay());
        tvCodeChip.setText(profile.riderCode);

        etProfileName.setText(profile.name);
        etProfilePhone.setText(profile.phone);
        etProfileAddress.setText(profile.address);
        tvSignInMethod.setText(profile.authProvider + " Account");
        tvMemberSince.setText(profile.memberSince);

        if (UserProfile.ROLE_SHOP_OWNER.equals(profile.role)) {
            tvStat1Value.setText(String.valueOf(MotoGoRepository.countWithRider()));
            tvStat1Label.setText("Motors with riders");
            tvStat2Value.setText(MotoGoRepository.peso(MotoGoRepository.totalEarnings()));
            tvStat2Label.setText("Shop earnings");

            tvRoleDetailLabel.setText(R.string.shop_name_label);
            etRoleDetail.setHint(R.string.shop_name_label);
            etRoleDetail.setText(profile.shopName);
            etRoleDetail.setEnabled(true);
        } else if (UserProfile.ROLE_ADMIN.equals(profile.role)) {
            tvStat1Value.setText(String.valueOf(MotoGoRepository.PROFILES.size()));
            tvStat1Label.setText("Total users");
            tvStat2Value.setText(String.valueOf(MotoGoRepository.BOOKINGS.size()));
            tvStat2Label.setText("Total bookings");

            tvRoleDetailLabel.setText(R.string.access_level);
            etRoleDetail.setText("Full Platform Administrator");
            etRoleDetail.setEnabled(false);
        } else {
            tvStat1Value.setText(String.valueOf(MotoGoRepository.countBookingsForRider(profile.name)));
            tvStat1Label.setText("My bookings");
            tvStat2Value.setText(String.valueOf(MotoGoRepository.countActiveRentalsForRider(profile.name)));
            tvStat2Label.setText("Active rentals");

            tvRoleDetailLabel.setText(R.string.license_number);
            etRoleDetail.setHint(R.string.license_number);
            etRoleDetail.setText(profile.licenseNumber);
            etRoleDetail.setEnabled(true);
        }
    }

    private void saveChanges() {
        String name = etProfileName.getText().toString().trim();
        if (name.isEmpty()) {
            Toast.makeText(requireContext(), "Name cannot be empty.", Toast.LENGTH_SHORT).show();
            return;
        }
        String phone = etProfilePhone.getText().toString().trim();
        String address = etProfileAddress.getText().toString().trim();
        String roleDetail = etRoleDetail.getText().toString().trim();

        btnSaveProfile.setEnabled(false);
        btnSaveProfile.setText("Saving...");

        MotoGoRepository.updateCurrentProfile(name, phone, address, roleDetail,
                new MotoGoRepository.Callback<UserProfile>() {
                    @Override
                    public void onSuccess(UserProfile updated) {
                        if (!isAdded()) {
                            return;
                        }
                        btnSaveProfile.setEnabled(true);
                        btnSaveProfile.setText(R.string.save_profile);
                        bindProfile();
                        Toast.makeText(requireContext(), "Profile saved to Supabase.",
                                Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String message) {
                        if (!isAdded()) {
                            return;
                        }
                        btnSaveProfile.setEnabled(true);
                        btnSaveProfile.setText(R.string.save_profile);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private static String initials(String name) {
        if (name == null || name.trim().isEmpty()) {
            return "MG";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return (parts[0].substring(0, 1) + parts[1].substring(0, 1)).toUpperCase();
    }

    @Override
    public int getNavTabIndex() {
        return getArguments() != null
                ? getArguments().getInt(ARG_NAV_TAB_INDEX, BottomNav.CUSTOMER_PROFILE)
                : BottomNav.CUSTOMER_PROFILE;
    }
}
