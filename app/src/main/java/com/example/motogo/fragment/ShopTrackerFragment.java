package com.example.motogo.fragment;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.motogo.R;
import com.example.motogo.ShopOwnerActivity;
import com.example.motogo.adapter.BookingAdapter;
import com.example.motogo.adapter.TrackerBookingAdapter;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Booking;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;
import com.example.motogo.ui.TrackerMapView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Shop owner: motorcycle tracker hub tab backed by Supabase.
 */
public class ShopTrackerFragment extends Fragment
        implements TrackerBookingAdapter.Listener, NavTabAware {

    private static final int FILTER_ALL = 0;
    private static final int FILTER_WITH_RIDER = 1;
    private static final int FILTER_AT_SHOP = 2;

    private int activeFilter = FILTER_ALL;
    private String searchQuery = "";

    private TextView tvSubtitle;
    private TextView chipAll;
    private TextView chipWithRider;
    private TextView chipAtShop;
    private ListView listTracker;
    private TextView tvEmpty;
    private TrackerMapView fleetMapView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_shop_tracker, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvSubtitle = view.findViewById(R.id.tvSubtitle);
        chipAll = view.findViewById(R.id.chipAll);
        chipWithRider = view.findViewById(R.id.chipWithRider);
        chipAtShop = view.findViewById(R.id.chipAtShop);
        listTracker = view.findViewById(R.id.listTracker);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        EditText etSearchRider = view.findViewById(R.id.etSearchRider);

        view.findViewById(R.id.btnBack).setOnClickListener(v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).navigateBack();
            }
        });

        View mapHeader = getLayoutInflater().inflate(
                R.layout.view_tracker_fleet_header, listTracker, false);
        fleetMapView = mapHeader.findViewById(R.id.fleetMapView);
        fleetMapView.setOnBookingPinClickListener(this::openMotorTracker);
        listTracker.addHeaderView(mapHeader, null, false);

        chipAll.setOnClickListener(v -> setFilter(FILTER_ALL));
        chipWithRider.setOnClickListener(v -> setFilter(FILTER_WITH_RIDER));
        chipAtShop.setOnClickListener(v -> setFilter(FILTER_AT_SHOP));

        etSearchRider.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
                // Not needed.
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                searchQuery = text == null ? "" : text.toString().trim().toLowerCase(Locale.US);
                refreshTrackerList();
            }

            @Override
            public void afterTextChanged(Editable text) {
                // Not needed.
            }
        });

        refreshTrackerList();
        fetchBookings();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listTracker != null) {
            fetchBookings();
        }
    }

    private void fetchBookings() {
        MotoGoRepository.fetchBookings(new MotoGoRepository.Callback<List<Booking>>() {
            @Override
            public void onSuccess(List<Booking> result) {
                if (isAdded()) {
                    refreshTrackerList();
                }
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Unable to sync tracker: " + message,
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void setFilter(int filter) {
        activeFilter = filter;
        refreshTrackerList();
    }

    private void refreshTrackerList() {
        if (!isAdded()) {
            return;
        }
        int withRiderCount = MotoGoRepository.countWithRider();
        int atShopCount = MotoGoRepository.countAtShop();
        tvSubtitle.setText(withRiderCount + " with rider  \u2022  " + atShopCount + " at shop");

        styleFilterChip(chipAll, activeFilter == FILTER_ALL);
        styleFilterChip(chipWithRider, activeFilter == FILTER_WITH_RIDER);
        styleFilterChip(chipAtShop, activeFilter == FILTER_AT_SHOP);

        List<Booking> allNewest = BookingAdapter.newestFirst(MotoGoRepository.BOOKINGS);
        fleetMapView.setFleetBookings(allNewest);

        List<Booking> filtered = new ArrayList<>();
        for (Booking booking : allNewest) {
            if (activeFilter == FILTER_WITH_RIDER && !booking.isWithRider()) {
                continue;
            }
            if (activeFilter == FILTER_AT_SHOP && booking.isWithRider()) {
                continue;
            }
            if (!searchQuery.isEmpty() && !matchesQuery(booking, searchQuery)) {
                continue;
            }
            filtered.add(booking);
        }

        TrackerBookingAdapter adapter = new TrackerBookingAdapter(requireContext(), filtered, this);
        listTracker.setAdapter(adapter);
        listTracker.setOnItemClickListener((parent, view, position, id) -> {
            int dataIndex = position - listTracker.getHeaderViewsCount();
            if (dataIndex >= 0 && dataIndex < filtered.size()) {
                openMotorTracker(filtered.get(dataIndex));
            }
        });

        tvEmpty.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private boolean matchesQuery(Booking booking, String query) {
        return booking.getRiderName().toLowerCase(Locale.US).contains(query)
                || booking.getRiderId().toLowerCase(Locale.US).contains(query)
                || booking.getTrackerCode().toLowerCase(Locale.US).contains(query)
                || booking.getMotorcycleName().toLowerCase(Locale.US).contains(query)
                || booking.getCurrentLocationLabel().toLowerCase(Locale.US).contains(query);
    }

    private void styleFilterChip(TextView chip, boolean selected) {
        if (selected) {
            chip.setBackgroundResource(R.drawable.bg_pill_green);
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.moto_green_dark));
        } else {
            chip.setBackgroundResource(R.drawable.bg_card);
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
        }
    }

    private void openMotorTracker(Booking booking) {
        if (getActivity() instanceof ShopOwnerActivity) {
            ((ShopOwnerActivity) getActivity()).openMotorTracker(booking.getId());
        }
    }

    @Override
    public void onTrackClick(Booking booking) {
        openMotorTracker(booking);
    }

    @Override
    public void onCustodyActionClick(Booking booking) {
        String message;
        if (booking.isWithRider()) {
            booking.returnToShop(true, MotoGoRepository.currentTimeLabel());
            message = booking.getMotorcycleName() + " returned from " + booking.getRiderName() + ".";
        } else if (Booking.STATUS_CONFIRMED.equals(booking.getStatus())) {
            booking.releaseToRider(MotoGoRepository.currentTimeLabel());
            message = booking.getMotorcycleName() + " released to " + booking.getRiderName()
                    + ". Live tracking started.";
        } else if (Booking.STATUS_PENDING.equals(booking.getStatus())) {
            booking.setStatus(Booking.STATUS_CONFIRMED);
            booking.setLastUpdated(MotoGoRepository.currentTimeLabel());
            message = "Booking accepted. Tap Release to Rider when handed over.";
        } else {
            return;
        }

        refreshTrackerList();
        MotoGoRepository.updateBooking(booking, new MotoGoRepository.Callback<Booking>() {
            @Override
            public void onSuccess(Booking updated) {
                if (!isAdded()) {
                    return;
                }
                refreshTrackerList();
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String error) {
                if (!isAdded()) {
                    return;
                }
                Toast.makeText(requireContext(), "Sync error: " + error, Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.SHOP_TRACKER;
    }
}
