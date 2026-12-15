package com.example.motogo.fragment;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.motogo.R;
import com.example.motogo.ShopOwnerActivity;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Booking;
import com.example.motogo.model.Motorcycle;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.DetailRow;

import java.util.ArrayList;
import java.util.List;

/** Shop owner: live Supabase list of motorcycles with custody badges and full-screen + Add. */
public class ManageMotorcyclesFragment extends DetailListFragment {

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        showHeaderAction("+ Add", v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).openAddMotorcycle();
            }
        });
    }

    @Override
    protected void loadRows() {
        renderMotorcycles();
        MotoGoRepository.fetchMotorcycles(new MotoGoRepository.Callback<List<Motorcycle>>() {
            @Override
            public void onSuccess(List<Motorcycle> result) {
                if (isAdded()) {
                    renderMotorcycles();
                }
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Unable to load motorcycles: " + message,
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void renderMotorcycles() {
        List<DetailRow> rows = new ArrayList<>();
        for (Motorcycle motorcycle : MotoGoRepository.MOTORCYCLES) {
            Booking activeBooking = MotoGoRepository.findActiveRiderBookingForBike(
                    motorcycle.getName());
            String meta = motorcycle.getType() + " \u2022 " + motorcycle.getEngineCc();
            String badge = Booking.TRACK_AT_SHOP;
            if (activeBooking != null) {
                meta = "With " + activeBooking.getRiderName()
                        + " \u2022 " + activeBooking.getCurrentLocationLabel();
                badge = Booking.TRACK_WITH_RIDER;
            }
            rows.add(new DetailRow(motorcycle.getName())
                    .meta(meta)
                    .value(MotoGoRepository.peso(motorcycle.getPricePerDay()) + "/day")
                    .badge(badge));
        }
        showRows(getString(R.string.manage_motorcycles),
                rows.size() + " motorcycles listed", rows,
                "No motorcycles yet. Tap + Add to list one.");
    }

    @Override
    public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
        Motorcycle motorcycle = MotoGoRepository.MOTORCYCLES.get(position);
        Booking activeBooking = MotoGoRepository.findActiveRiderBookingForBike(motorcycle.getName());
        if (activeBooking != null && getActivity() instanceof ShopOwnerActivity) {
            ((ShopOwnerActivity) getActivity()).openMotorTracker(activeBooking.getId());
        } else {
            Toast.makeText(requireContext(),
                    motorcycle.getName() + " is currently parked at the shop.",
                    Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.SHOP_DASHBOARD;
    }
}
