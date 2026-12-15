package com.example.motogo.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.motogo.AdminActivity;
import com.example.motogo.R;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Booking;
import com.example.motogo.model.Motorcycle;
import com.example.motogo.model.Shop;
import com.example.motogo.model.UserProfile;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;

import java.util.List;

/**
 * Admin dashboard content backed by live Supabase platform counts.
 */
public class AdminDashboardFragment extends Fragment implements NavTabAware {

    private TextView tvStatUsers;
    private TextView tvStatShops;
    private TextView tvStatMotorcycles;
    private TextView tvStatBookings;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_admin, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvStatUsers = view.findViewById(R.id.tvStatUsers);
        tvStatShops = view.findViewById(R.id.tvStatShops);
        tvStatMotorcycles = view.findViewById(R.id.tvStatMotorcycles);
        tvStatBookings = view.findViewById(R.id.tvStatBookings);
        TextView btnLogout = view.findViewById(R.id.btnLogout);
        Button btnManageUsers = view.findViewById(R.id.btnManageUsers);
        Button btnManageShops = view.findViewById(R.id.btnManageShops);
        Button btnManageMotorcycles = view.findViewById(R.id.btnManageMotorcycles);
        Button btnManageBookings = view.findViewById(R.id.btnManageBookings);

        btnLogout.setOnClickListener(v -> {
            if (getActivity() instanceof AdminActivity) {
                ((AdminActivity) getActivity()).logout();
            }
        });

        btnManageUsers.setOnClickListener(v -> openList(AdminListFragment.USERS));
        btnManageShops.setOnClickListener(v -> openList(AdminListFragment.SHOPS));
        btnManageMotorcycles.setOnClickListener(v -> openList(AdminListFragment.MOTORCYCLES));
        btnManageBookings.setOnClickListener(v -> openList(AdminListFragment.BOOKINGS));

        refreshDashboard();
        fetchAllTotals();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (tvStatUsers != null) {
            refreshDashboard();
            fetchAllTotals();
        }
    }

    private void fetchAllTotals() {
        MotoGoRepository.fetchProfiles(new MotoGoRepository.Callback<List<UserProfile>>() {
            @Override
            public void onSuccess(List<UserProfile> result) {
                if (isAdded()) {
                    refreshDashboard();
                }
            }

            @Override
            public void onError(String message) {
                // Keep cached totals.
            }
        });
        MotoGoRepository.fetchShops(new MotoGoRepository.Callback<List<Shop>>() {
            @Override
            public void onSuccess(List<Shop> result) {
                if (isAdded()) {
                    refreshDashboard();
                }
            }

            @Override
            public void onError(String message) {
                // Keep cached totals.
            }
        });
        MotoGoRepository.fetchMotorcycles(new MotoGoRepository.Callback<List<Motorcycle>>() {
            @Override
            public void onSuccess(List<Motorcycle> result) {
                if (isAdded()) {
                    refreshDashboard();
                }
            }

            @Override
            public void onError(String message) {
                // Keep cached totals.
            }
        });
        MotoGoRepository.fetchBookings(new MotoGoRepository.Callback<List<Booking>>() {
            @Override
            public void onSuccess(List<Booking> result) {
                if (isAdded()) {
                    refreshDashboard();
                }
            }

            @Override
            public void onError(String message) {
                // Keep cached totals.
            }
        });
    }

    private void openList(String type) {
        if (getActivity() instanceof AdminActivity) {
            ((AdminActivity) getActivity()).openAdminList(type);
        }
    }

    private void refreshDashboard() {
        tvStatUsers.setText(String.valueOf(MotoGoRepository.PROFILES.size()));
        tvStatShops.setText(String.valueOf(MotoGoRepository.SHOPS.size()));
        tvStatMotorcycles.setText(String.valueOf(MotoGoRepository.MOTORCYCLES.size()));
        tvStatBookings.setText(String.valueOf(MotoGoRepository.BOOKINGS.size()));
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.ADMIN_DASHBOARD;
    }
}
