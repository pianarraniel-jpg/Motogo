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

import com.example.motogo.R;
import com.example.motogo.ShopOwnerActivity;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Booking;
import com.example.motogo.model.Motorcycle;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;

import java.util.List;

/**
 * Shop owner dashboard content backed by live Supabase totals.
 */
public class ShopDashboardFragment extends Fragment implements NavTabAware {

    private TextView tvStatMotorcycles;
    private TextView tvStatPending;
    private TextView tvStatConfirmed;
    private TextView tvStatEarnings;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_shop_owner, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvStatMotorcycles = view.findViewById(R.id.tvStatMotorcycles);
        tvStatPending = view.findViewById(R.id.tvStatPending);
        tvStatConfirmed = view.findViewById(R.id.tvStatConfirmed);
        tvStatEarnings = view.findViewById(R.id.tvStatEarnings);
        TextView btnLogout = view.findViewById(R.id.btnLogout);
        Button btnManageShop = view.findViewById(R.id.btnManageShop);
        Button btnTrackMotorcycles = view.findViewById(R.id.btnTrackMotorcycles);

        btnLogout.setOnClickListener(v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).logout();
            }
        });

        btnManageShop.setOnClickListener(v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).openShopActions();
            }
        });

        btnTrackMotorcycles.setOnClickListener(v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).selectTab(BottomNav.SHOP_TRACKER);
            }
        });

        refreshDashboard();
        fetchLiveStats();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (tvStatMotorcycles != null) {
            refreshDashboard();
            fetchLiveStats();
        }
    }

    private void fetchLiveStats() {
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

    private void refreshDashboard() {
        tvStatMotorcycles.setText(String.valueOf(MotoGoRepository.MOTORCYCLES.size()));
        tvStatPending.setText(String.valueOf(MotoGoRepository.countByStatus(Booking.STATUS_PENDING)));
        tvStatConfirmed.setText(String.valueOf(MotoGoRepository.countByStatus(Booking.STATUS_CONFIRMED)));
        tvStatEarnings.setText(MotoGoRepository.peso(MotoGoRepository.totalEarnings()));
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.SHOP_DASHBOARD;
    }
}
