package com.example.motogo.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.motogo.CustomerHomeActivity;
import com.example.motogo.R;
import com.example.motogo.adapter.BookingAdapter;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Booking;
import com.example.motogo.model.UserProfile;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;

import java.util.ArrayList;
import java.util.List;

/**
 * Customer bookings tab backed by live Supabase queries. Tap any booking to track it.
 */
public class MyBookingsFragment extends Fragment implements NavTabAware {

    private ListView listBookings;
    private TextView tvEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_my_bookings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        listBookings = view.findViewById(R.id.listBookings);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        view.findViewById(R.id.btnBack).setOnClickListener(v -> {
            if (getActivity() instanceof CustomerHomeActivity) {
                ((CustomerHomeActivity) getActivity()).navigateBack();
            }
        });

        renderBookings(MotoGoRepository.BOOKINGS);
        loadBookings();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listBookings != null) {
            loadBookings();
        }
    }

    private void loadBookings() {
        MotoGoRepository.fetchBookings(new MotoGoRepository.Callback<List<Booking>>() {
            @Override
            public void onSuccess(List<Booking> result) {
                if (!isAdded()) {
                    return;
                }
                renderBookings(result);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                Toast.makeText(requireContext(), "Unable to load bookings: " + message,
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void renderBookings(List<Booking> source) {
        UserProfile profile = MotoGoRepository.currentProfile;
        List<Booking> mine = new ArrayList<>();
        for (Booking booking : BookingAdapter.newestFirst(source)) {
            if (profile == null
                    || profile.id.equals(booking.getRiderUserId())
                    || profile.name.equalsIgnoreCase(booking.getRiderName())) {
                mine.add(booking);
            }
        }

        listBookings.setAdapter(new BookingAdapter(requireContext(), mine));
        listBookings.setOnItemClickListener((parent, view, position, id) -> {
            Booking selected = mine.get(position);
            if (getActivity() instanceof CustomerHomeActivity) {
                ((CustomerHomeActivity) getActivity()).openMotorTracker(selected.getId());
            }
        });
        tvEmpty.setVisibility(mine.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.CUSTOMER_BOOKINGS;
    }
}
