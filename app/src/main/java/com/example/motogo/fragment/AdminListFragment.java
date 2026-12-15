package com.example.motogo.fragment;

import android.os.Bundle;
import android.widget.Toast;

import com.example.motogo.R;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Booking;
import com.example.motogo.model.Motorcycle;
import com.example.motogo.model.Shop;
import com.example.motogo.model.UserProfile;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.DetailRow;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin: one live Supabase list component (users, shops, motorcycles, bookings).
 */
public class AdminListFragment extends DetailListFragment {

    public static final String USERS = "users";
    public static final String SHOPS = "shops";
    public static final String MOTORCYCLES = "motorcycles";
    public static final String BOOKINGS = "bookings";

    private static final String ARG_TYPE = "arg_type";

    public static AdminListFragment newInstance(String type) {
        Bundle args = new Bundle();
        args.putString(ARG_TYPE, type);
        AdminListFragment fragment = new AdminListFragment();
        fragment.setArguments(args);
        return fragment;
    }

    private String getListType() {
        String type = getArguments() != null ? getArguments().getString(ARG_TYPE) : null;
        return type == null ? USERS : type;
    }

    @Override
    protected void loadRows() {
        renderCurrentType();
        String type = getListType();
        if (USERS.equals(type)) {
            MotoGoRepository.fetchProfiles(new MotoGoRepository.Callback<List<UserProfile>>() {
                @Override
                public void onSuccess(List<UserProfile> result) {
                    if (isAdded()) {
                        renderCurrentType();
                    }
                }

                @Override
                public void onError(String message) {
                    showError(message);
                }
            });
        } else if (SHOPS.equals(type)) {
            MotoGoRepository.fetchShops(new MotoGoRepository.Callback<List<Shop>>() {
                @Override
                public void onSuccess(List<Shop> result) {
                    if (isAdded()) {
                        renderCurrentType();
                    }
                }

                @Override
                public void onError(String message) {
                    showError(message);
                }
            });
        } else if (MOTORCYCLES.equals(type)) {
            MotoGoRepository.fetchMotorcycles(new MotoGoRepository.Callback<List<Motorcycle>>() {
                @Override
                public void onSuccess(List<Motorcycle> result) {
                    if (isAdded()) {
                        renderCurrentType();
                    }
                }

                @Override
                public void onError(String message) {
                    showError(message);
                }
            });
        } else {
            MotoGoRepository.fetchBookings(new MotoGoRepository.Callback<List<Booking>>() {
                @Override
                public void onSuccess(List<Booking> result) {
                    if (isAdded()) {
                        renderCurrentType();
                    }
                }

                @Override
                public void onError(String message) {
                    showError(message);
                }
            });
        }
    }

    private void renderCurrentType() {
        String type = getListType();
        if (USERS.equals(type)) {
            showRows(getString(R.string.manage_users),
                    MotoGoRepository.PROFILES.size() + " accounts on MotoGo", userRows(),
                    "No accounts yet.");
        } else if (SHOPS.equals(type)) {
            showRows(getString(R.string.manage_shops),
                    MotoGoRepository.SHOPS.size() + " registered shops", shopRows(),
                    "No shops yet.");
        } else if (MOTORCYCLES.equals(type)) {
            showRows(getString(R.string.manage_motorcycles),
                    MotoGoRepository.MOTORCYCLES.size() + " motorcycles listed", motorcycleRows(),
                    "No motorcycles yet.");
        } else {
            showRows(getString(R.string.manage_bookings),
                    MotoGoRepository.BOOKINGS.size() + " bookings in total", bookingRows(),
                    "No bookings yet.");
        }
    }

    private void showError(String message) {
        if (isAdded()) {
            Toast.makeText(requireContext(), "Unable to load data: " + message,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private List<DetailRow> userRows() {
        List<DetailRow> rows = new ArrayList<>();
        for (UserProfile user : MotoGoRepository.PROFILES) {
            rows.add(new DetailRow(user.name)
                    .meta(user.getRoleDisplay() + " \u2022 " + user.email)
                    .value(user.riderCode)
                    .icon(R.drawable.ic_users, R.color.moto_green, R.drawable.bg_circle_light));
        }
        return rows;
    }

    private List<DetailRow> shopRows() {
        List<DetailRow> rows = new ArrayList<>();
        for (Shop shop : MotoGoRepository.SHOPS) {
            int bikes = 0;
            for (Motorcycle motorcycle : MotoGoRepository.MOTORCYCLES) {
                if (motorcycle.getShopName().equals(shop.name)) {
                    bikes++;
                }
            }
            rows.add(new DetailRow(shop.name)
                    .meta(shop.city + " \u2022 " + (bikes == 1 ? "1 motorcycle" : bikes + " motorcycles"))
                    .icon(R.drawable.ic_shop, R.color.pending_text, R.drawable.bg_oval_amber));
        }
        return rows;
    }

    private List<DetailRow> motorcycleRows() {
        List<DetailRow> rows = new ArrayList<>();
        for (Motorcycle motorcycle : MotoGoRepository.MOTORCYCLES) {
            rows.add(new DetailRow(motorcycle.getName())
                    .meta(motorcycle.getShopName() + " \u2022 " + motorcycle.getLocation())
                    .value(MotoGoRepository.peso(motorcycle.getPricePerDay()) + "/day")
                    .icon(R.drawable.ic_bike, R.color.completed_text, R.drawable.bg_oval_blue));
        }
        return rows;
    }

    private List<DetailRow> bookingRows() {
        List<DetailRow> rows = new ArrayList<>();
        for (Booking booking : MotoGoRepository.BOOKINGS) {
            rows.add(new DetailRow(booking.getMotorcycleName())
                    .meta(booking.getRiderName() + " \u2022 " + booking.getTrackerState()
                            + "\n" + booking.getShopName())
                    .badge(booking.getStatus())
                    .value(MotoGoRepository.peso(booking.getTotal()))
                    .icon(R.drawable.ic_calendar, R.color.moto_green, R.drawable.bg_circle_light));
        }
        return rows;
    }

    @Override
    public int getNavTabIndex() {
        String type = getListType();
        if (USERS.equals(type)) {
            return BottomNav.ADMIN_USERS;
        } else if (BOOKINGS.equals(type)) {
            return BottomNav.ADMIN_BOOKINGS;
        }
        return BottomNav.ADMIN_DASHBOARD;
    }
}
