package com.example.motogo.fragment;

import android.view.View;
import android.widget.AdapterView;
import android.widget.Toast;

import com.example.motogo.R;
import com.example.motogo.ShopOwnerActivity;
import com.example.motogo.adapter.BookingAdapter;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Booking;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.DetailRow;

import java.util.ArrayList;
import java.util.List;

/**
 * Shop owner: live Supabase bookings with status, rider, and custody state.
 */
public class ShopBookingsFragment extends DetailListFragment {

    private final List<Booking> bookings = new ArrayList<>();

    @Override
    protected void loadRows() {
        renderRows();
        MotoGoRepository.fetchBookings(new MotoGoRepository.Callback<List<Booking>>() {
            @Override
            public void onSuccess(List<Booking> result) {
                if (isAdded()) {
                    renderRows();
                }
            }

            @Override
            public void onError(String message) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), "Unable to load bookings: " + message,
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void renderRows() {
        List<DetailRow> rows = buildRows();
        showRows(getString(R.string.view_bookings),
                bookings.size() + " bookings in total", rows,
                "No bookings yet.");
    }

    @Override
    public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
        if (getActivity() instanceof ShopOwnerActivity) {
            ((ShopOwnerActivity) getActivity()).openManageBooking(bookings.get(position).getId());
        }
    }

    private List<DetailRow> buildRows() {
        bookings.clear();
        bookings.addAll(BookingAdapter.newestFirst(MotoGoRepository.BOOKINGS));

        List<DetailRow> rows = new ArrayList<>();
        for (Booking booking : bookings) {
            rows.add(new DetailRow(booking.getMotorcycleName())
                    .meta(booking.getRiderName() + " \u2022 " + booking.getTrackerState()
                            + "\n" + booking.getDateRange())
                    .value(MotoGoRepository.peso(booking.getTotal()))
                    .badge(booking.getStatus())
                    .icon(R.drawable.ic_calendar, R.color.moto_green,
                            R.drawable.bg_circle_light));
        }
        return rows;
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.SHOP_BOOKINGS;
    }
}
