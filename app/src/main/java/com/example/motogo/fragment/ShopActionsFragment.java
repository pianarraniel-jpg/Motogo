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
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;

import java.util.List;

/**
 * Shop owner actions screen hosted inside the global shop shell.
 */
public class ShopActionsFragment extends Fragment implements NavTabAware {

    private TextView tvPendingList;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_shop_actions, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvPendingList = view.findViewById(R.id.tvPendingList);
        TextView btnBack = view.findViewById(R.id.btnBack);
        Button btnAddMotorcycle = view.findViewById(R.id.btnAddMotorcycle);
        Button btnManageMotorcycles = view.findViewById(R.id.btnManageMotorcycles);
        Button btnViewBookings = view.findViewById(R.id.btnViewBookings);
        Button btnPendingRequests = view.findViewById(R.id.btnPendingRequests);
        Button btnTracker = view.findViewById(R.id.btnTracker);

        btnBack.setOnClickListener(v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).navigateBack();
            }
        });

        btnAddMotorcycle.setOnClickListener(v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).openAddMotorcycle();
            }
        });

        btnManageMotorcycles.setOnClickListener(v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).openManageMotorcycles();
            }
        });

        btnViewBookings.setOnClickListener(v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).selectTab(BottomNav.SHOP_BOOKINGS);
            }
        });

        btnTracker.setOnClickListener(v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).selectTab(BottomNav.SHOP_TRACKER);
            }
        });

        View.OnClickListener openPending = v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).selectTab(BottomNav.SHOP_REQUESTS);
            }
        };
        btnPendingRequests.setOnClickListener(openPending);
        view.findViewById(R.id.llPendingCard).setOnClickListener(openPending);

        refreshPendingText();
        MotoGoRepository.fetchBookings(new MotoGoRepository.Callback<List<Booking>>() {
            @Override
            public void onSuccess(List<Booking> result) {
                if (isAdded()) {
                    refreshPendingText();
                }
            }

            @Override
            public void onError(String message) {
                // Keep current summary.
            }
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        if (tvPendingList != null) {
            refreshPendingText();
        }
    }

    private void refreshPendingText() {
        int pending = MotoGoRepository.countByStatus(Booking.STATUS_PENDING);
        String summary;
        if (pending == 0) {
            summary = "No pending requests. All bookings are handled.";
        } else if (pending == 1) {
            summary = "1 request waiting: " + joinPendingNames();
        } else {
            summary = pending + " requests waiting: " + joinPendingNames();
        }
        tvPendingList.setText(summary);
    }

    private String joinPendingNames() {
        StringBuilder builder = new StringBuilder();
        for (Booking booking : MotoGoRepository.BOOKINGS) {
            if (Booking.STATUS_PENDING.equals(booking.getStatus())) {
                if (builder.length() > 0) {
                    builder.append(", ");
                }
                builder.append(booking.getMotorcycleName());
            }
        }
        return builder.toString();
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.SHOP_DASHBOARD;
    }
}
