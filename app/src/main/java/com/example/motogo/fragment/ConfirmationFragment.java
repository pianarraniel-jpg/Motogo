package com.example.motogo.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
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
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;

/**
 * Confirmation component showing the newly created Supabase booking and a shortcut to track it.
 */
public class ConfirmationFragment extends Fragment implements NavTabAware {

    private static final String ARG_BOOKING_ID = "arg_booking_id";

    public static ConfirmationFragment newInstance(int bookingId) {
        Bundle args = new Bundle();
        args.putInt(ARG_BOOKING_ID, bookingId);
        ConfirmationFragment fragment = new ConfirmationFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_confirmation, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        int bookingId = getArguments() != null ? getArguments().getInt(ARG_BOOKING_ID, -1) : -1;
        Booking booking = MotoGoRepository.findBooking(bookingId);
        if (booking == null) {
            Toast.makeText(requireContext(), "Booking not found.", Toast.LENGTH_SHORT).show();
            if (getActivity() instanceof CustomerHomeActivity) {
                ((CustomerHomeActivity) getActivity()).selectTab(BottomNav.CUSTOMER_HOME);
            }
            return;
        }

        TextView tvMotorcycle = view.findViewById(R.id.tvMotorcycle);
        TextView tvPickup = view.findViewById(R.id.tvPickup);
        TextView tvReturn = view.findViewById(R.id.tvReturn);
        TextView tvTotal = view.findViewById(R.id.tvTotal);
        TextView tvStatus = view.findViewById(R.id.tvStatus);
        Button btnTrackBooking = view.findViewById(R.id.btnTrackBooking);
        Button btnViewBookings = view.findViewById(R.id.btnViewBookings);
        Button btnBackHome = view.findViewById(R.id.btnBackHome);

        tvMotorcycle.setText(booking.getMotorcycleName());
        tvPickup.setText(booking.getPickupDate());
        tvReturn.setText(booking.getReturnDate());
        tvTotal.setText(MotoGoRepository.peso(booking.getTotal()));
        BookingAdapter.styleStatusBadge(requireContext(), tvStatus, booking.getStatus());

        btnTrackBooking.setOnClickListener(v -> {
            if (getActivity() instanceof CustomerHomeActivity) {
                ((CustomerHomeActivity) getActivity()).openMotorTracker(booking.getId());
            }
        });

        btnViewBookings.setOnClickListener(v -> {
            if (getActivity() instanceof CustomerHomeActivity) {
                ((CustomerHomeActivity) getActivity()).selectTab(BottomNav.CUSTOMER_BOOKINGS);
            }
        });

        btnBackHome.setOnClickListener(v -> {
            if (getActivity() instanceof CustomerHomeActivity) {
                ((CustomerHomeActivity) getActivity()).selectTab(BottomNav.CUSTOMER_HOME);
            }
        });
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.CUSTOMER_BOOKINGS;
    }
}
