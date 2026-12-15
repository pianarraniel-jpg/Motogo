package com.example.motogo.fragment;

import android.view.View;
import android.widget.AdapterView;
import android.widget.Toast;

import com.example.motogo.R;
import com.example.motogo.ShopOwnerActivity;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Booking;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.DetailRow;

import java.util.ArrayList;
import java.util.List;

/**
 * Shop owner: pending booking requests backed by Supabase.
 */
public class ShopRequestsFragment extends DetailListFragment {

    private final List<Booking> pendingBookings = new ArrayList<>();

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
                    Toast.makeText(requireContext(), "Unable to load requests: " + message,
                            Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void renderRows() {
        List<DetailRow> rows = buildRows();
        showRows(getString(R.string.pending_requests),
                subtitle(), rows,
                "No pending requests. All bookings are handled.");
    }

    @Override
    public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
        if (getActivity() instanceof ShopOwnerActivity) {
            ((ShopOwnerActivity) getActivity())
                    .openManageBooking(pendingBookings.get(position).getId());
        }
    }

    private String subtitle() {
        int pending = pendingBookings.size();
        return pending == 0
                ? "No pending requests"
                : pending + (pending == 1 ? " request waiting" : " requests waiting");
    }

    private List<DetailRow> buildRows() {
        pendingBookings.clear();
        for (Booking booking : MotoGoRepository.BOOKINGS) {
            if (Booking.STATUS_PENDING.equals(booking.getStatus())) {
                pendingBookings.add(booking);
            }
        }

        List<DetailRow> rows = new ArrayList<>();
        for (Booking booking : pendingBookings) {
            rows.add(new DetailRow(booking.getMotorcycleName())
                    .meta(booking.getRiderName() + " \u2022 " + booking.getDateRange())
                    .value(getString(R.string.review))
                    .badge(booking.getStatus())
                    .icon(R.drawable.ic_calendar, R.color.pending_text,
                            R.drawable.bg_oval_amber));
        }
        return rows;
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.SHOP_REQUESTS;
    }
}
