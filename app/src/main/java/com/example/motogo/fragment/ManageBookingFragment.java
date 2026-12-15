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

import com.example.motogo.R;
import com.example.motogo.ShopOwnerActivity;
import com.example.motogo.adapter.BookingAdapter;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Booking;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;

/**
 * Shop owner: one Supabase booking detail component with live custody and status updates.
 */
public class ManageBookingFragment extends Fragment implements NavTabAware {

    private static final String ARG_BOOKING_ID = "arg_manage_booking_id";

    private Booking booking;
    private TextView tvRider;
    private TextView tvLocation;
    private TextView tvStatus;
    private TextView tvNote;
    private Button btnAccept;
    private Button btnCancel;
    private Button btnRelease;
    private Button btnReturned;
    private Button btnSetAtShop;

    public static ManageBookingFragment newInstance(int bookingId) {
        Bundle args = new Bundle();
        args.putInt(ARG_BOOKING_ID, bookingId);
        ManageBookingFragment fragment = new ManageBookingFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_manage_booking, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        int bookingId = getArguments() != null ? getArguments().getInt(ARG_BOOKING_ID, -1) : -1;
        booking = MotoGoRepository.findBooking(bookingId);
        if (booking == null) {
            Toast.makeText(requireContext(), "Booking not found.", Toast.LENGTH_SHORT).show();
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).navigateBack();
            }
            return;
        }

        TextView tvSubtitle = view.findViewById(R.id.tvSubtitle);
        TextView tvBike = view.findViewById(R.id.tvBike);
        TextView tvShop = view.findViewById(R.id.tvShop);
        TextView tvPickup = view.findViewById(R.id.tvPickup);
        TextView tvReturn = view.findViewById(R.id.tvReturn);
        TextView tvRentalLabel = view.findViewById(R.id.tvRentalLabel);
        TextView tvRental = view.findViewById(R.id.tvRental);
        TextView tvDeposit = view.findViewById(R.id.tvDeposit);
        TextView tvTotal = view.findViewById(R.id.tvTotal);
        tvRider = view.findViewById(R.id.tvRider);
        tvLocation = view.findViewById(R.id.tvLocation);
        tvStatus = view.findViewById(R.id.tvStatus);
        tvNote = view.findViewById(R.id.tvNote);
        Button btnTrackMotor = view.findViewById(R.id.btnTrackMotor);
        btnAccept = view.findViewById(R.id.btnAccept);
        btnCancel = view.findViewById(R.id.btnCancel);
        btnRelease = view.findViewById(R.id.btnRelease);
        btnReturned = view.findViewById(R.id.btnReturned);
        btnSetAtShop = view.findViewById(R.id.btnSetAtShop);
        TextView btnBack = view.findViewById(R.id.btnBack);

        tvSubtitle.setText("Booking #" + booking.getId() + " \u2022 " + booking.getTrackerCode());
        tvBike.setText(booking.getMotorcycleName());
        tvShop.setText(booking.getShopName());
        tvPickup.setText(booking.getPickupDate());
        tvReturn.setText(booking.getReturnDate());
        tvRentalLabel.setText("Rental fee (" + dayLabel(booking.getDays()) + ")");
        tvRental.setText(MotoGoRepository.peso(booking.getRentalFee()));
        tvDeposit.setText(MotoGoRepository.peso(booking.getDeposit()));
        tvTotal.setText(MotoGoRepository.peso(booking.getTotal()));

        btnBack.setOnClickListener(v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).navigateBack();
            }
        });
        btnTrackMotor.setOnClickListener(v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).openMotorTracker(booking.getId());
            }
        });
        btnAccept.setOnClickListener(v -> changeStatus(Booking.STATUS_CONFIRMED,
                booking.getMotorcycleName() + " accepted."));
        btnCancel.setOnClickListener(v -> changeStatus(Booking.STATUS_CANCELLED,
                booking.getMotorcycleName() + " cancelled."));
        btnRelease.setOnClickListener(v -> {
            booking.releaseToRider(MotoGoRepository.currentTimeLabel());
            persistBooking("Motorcycle released to " + booking.getRiderName()
                    + ". Live tracking is now active.");
        });
        btnReturned.setOnClickListener(v -> {
            booking.returnToShop(true, MotoGoRepository.currentTimeLabel());
            persistBooking("Motorcycle returned to the shop.");
        });
        btnSetAtShop.setOnClickListener(v -> {
            booking.returnToShop(false, MotoGoRepository.currentTimeLabel());
            persistBooking("Motorcycle set back to At shop.");
        });

        refreshStatus();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (booking != null && tvStatus != null) {
            refreshStatus();
        }
    }

    private void changeStatus(String status, String message) {
        booking.setStatus(status);
        booking.setLastUpdated(MotoGoRepository.currentTimeLabel());
        persistBooking(message);
    }

    private void persistBooking(String successMessage) {
        refreshStatus();
        MotoGoRepository.updateBooking(booking, new MotoGoRepository.Callback<Booking>() {
            @Override
            public void onSuccess(Booking updated) {
                if (!isAdded()) {
                    return;
                }
                booking = updated;
                refreshStatus();
                Toast.makeText(requireContext(), successMessage, Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                Toast.makeText(requireContext(), "Sync error: " + message,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void refreshStatus() {
        BookingAdapter.styleStatusBadge(requireContext(), tvStatus, booking.getStatus());
        tvRider.setText(getString(R.string.rider) + ": " + booking.getRiderName()
                + " (" + booking.getRiderId() + ") \u2022 " + booking.getTrackerState());
        tvLocation.setText(booking.getCurrentLocationLabel()
                + (booking.isWithRider() ? " \u2022 " + booking.getDistanceLabel() : ""));

        boolean pending = Booking.STATUS_PENDING.equals(booking.getStatus());
        boolean confirmed = Booking.STATUS_CONFIRMED.equals(booking.getStatus());
        boolean withRider = booking.isWithRider();

        btnAccept.setVisibility(pending ? View.VISIBLE : View.GONE);
        btnRelease.setVisibility(confirmed && !withRider ? View.VISIBLE : View.GONE);
        btnReturned.setVisibility(withRider ? View.VISIBLE : View.GONE);
        btnSetAtShop.setVisibility(withRider ? View.VISIBLE : View.GONE);
        btnCancel.setVisibility((pending || confirmed) && !withRider ? View.VISIBLE : View.GONE);

        String note;
        if (withRider) {
            note = "The motorcycle is with " + booking.getRiderName() + " now ("
                    + booking.getCurrentLocationLabel() + ").";
        } else if (Booking.STATUS_COMPLETED.equals(booking.getStatus())) {
            note = "This rental is finished and the motorcycle is back at the shop.";
        } else if (Booking.STATUS_CANCELLED.equals(booking.getStatus())) {
            note = "This booking is cancelled.";
        } else {
            note = "The motorcycle is at the shop.";
        }
        tvNote.setText(note);
        tvNote.setVisibility(View.VISIBLE);
    }

    private static String dayLabel(int days) {
        return days == 1 ? "1 day" : days + " days";
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.SHOP_BOOKINGS;
    }
}
