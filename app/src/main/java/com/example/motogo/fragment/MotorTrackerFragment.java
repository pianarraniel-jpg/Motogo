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
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.motogo.BaseNavHostActivity;
import com.example.motogo.R;
import com.example.motogo.ShopOwnerActivity;
import com.example.motogo.adapter.BookingAdapter;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Booking;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;
import com.example.motogo.ui.TrackerMapView;

/**
 * Live motorcycle tracker component for a single Supabase booking, tracked uniquely by rider.
 */
public class MotorTrackerFragment extends Fragment implements NavTabAware {

    private static final String ARG_BOOKING_ID = "arg_tracker_booking_id";
    private static final String ARG_IS_SHOP_OWNER = "arg_tracker_is_shop_owner";

    private Booking booking;
    private boolean isShopOwner;

    private TrackerMapView trackerMapView;
    private TextView tvSubtitle;
    private TextView tvLiveBadge;
    private TextView tvCurrentArea;
    private TextView tvCoordinates;
    private TextView tvDistance;
    private TextView tvLastUpdated;
    private TextView tvBikeName;
    private TextView tvShopAndDates;
    private TextView tvBookingStatus;
    private TextView tvRiderName;
    private TextView tvRiderId;
    private TextView tvCustodyBadge;
    private TextView tvStepBooked;
    private TextView tvStepConfirmed;
    private TextView tvStepReleased;
    private TextView tvStepReturned;
    private TextView tvCustodyNote;

    private View llCustodyCard;
    private Button btnRefreshLocation;
    private Button btnAcceptBooking;
    private Button btnReleaseToRider;
    private Button btnMarkReturned;
    private Button btnSetAtShop;

    public static MotorTrackerFragment newInstance(int bookingId, boolean isShopOwner) {
        Bundle args = new Bundle();
        args.putInt(ARG_BOOKING_ID, bookingId);
        args.putBoolean(ARG_IS_SHOP_OWNER, isShopOwner);
        MotorTrackerFragment fragment = new MotorTrackerFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_motor_tracker, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        int bookingId = getArguments() != null ? getArguments().getInt(ARG_BOOKING_ID, -1) : -1;
        isShopOwner = getArguments() != null && getArguments().getBoolean(ARG_IS_SHOP_OWNER, false);
        booking = MotoGoRepository.findBooking(bookingId);
        if (booking == null) {
            Toast.makeText(requireContext(), "Booking not found.", Toast.LENGTH_SHORT).show();
            if (getActivity() instanceof BaseNavHostActivity) {
                ((BaseNavHostActivity) getActivity()).navigateBack();
            }
            return;
        }

        trackerMapView = view.findViewById(R.id.trackerMapView);
        tvSubtitle = view.findViewById(R.id.tvSubtitle);
        tvLiveBadge = view.findViewById(R.id.tvLiveBadge);
        tvCurrentArea = view.findViewById(R.id.tvCurrentArea);
        tvCoordinates = view.findViewById(R.id.tvCoordinates);
        tvDistance = view.findViewById(R.id.tvDistance);
        tvLastUpdated = view.findViewById(R.id.tvLastUpdated);
        tvBikeName = view.findViewById(R.id.tvBikeName);
        tvShopAndDates = view.findViewById(R.id.tvShopAndDates);
        tvBookingStatus = view.findViewById(R.id.tvBookingStatus);
        tvRiderName = view.findViewById(R.id.tvRiderName);
        tvRiderId = view.findViewById(R.id.tvRiderId);
        tvCustodyBadge = view.findViewById(R.id.tvCustodyBadge);
        tvStepBooked = view.findViewById(R.id.tvStepBooked);
        tvStepConfirmed = view.findViewById(R.id.tvStepConfirmed);
        tvStepReleased = view.findViewById(R.id.tvStepReleased);
        tvStepReturned = view.findViewById(R.id.tvStepReturned);
        tvCustodyNote = view.findViewById(R.id.tvCustodyNote);
        llCustodyCard = view.findViewById(R.id.llCustodyCard);
        btnRefreshLocation = view.findViewById(R.id.btnRefreshLocation);
        btnAcceptBooking = view.findViewById(R.id.btnAcceptBooking);
        btnReleaseToRider = view.findViewById(R.id.btnReleaseToRider);
        btnMarkReturned = view.findViewById(R.id.btnMarkReturned);
        btnSetAtShop = view.findViewById(R.id.btnSetAtShop);
        Button btnBookingDetails = view.findViewById(R.id.btnBookingDetails);

        view.findViewById(R.id.btnBack).setOnClickListener(v -> {
            if (getActivity() instanceof BaseNavHostActivity) {
                ((BaseNavHostActivity) getActivity()).navigateBack();
            }
        });

        btnRefreshLocation.setOnClickListener(v -> {
            booking.advanceSimulatedLocation(MotoGoRepository.currentTimeLabel());
            persistUpdate(booking.getRiderName() + " located at "
                    + booking.getCurrentLocationLabel());
        });

        btnAcceptBooking.setOnClickListener(v -> {
            booking.setStatus(Booking.STATUS_CONFIRMED);
            booking.setLastUpdated(MotoGoRepository.currentTimeLabel());
            persistUpdate("Booking confirmed. Ready to release to rider.");
        });

        btnReleaseToRider.setOnClickListener(v -> {
            booking.releaseToRider(MotoGoRepository.currentTimeLabel());
            persistUpdate("Released to " + booking.getRiderName() + ". Live tracking is active.");
        });

        btnMarkReturned.setOnClickListener(v -> {
            booking.returnToShop(true, MotoGoRepository.currentTimeLabel());
            persistUpdate("Motorcycle marked as returned to the shop.");
        });

        btnSetAtShop.setOnClickListener(v -> {
            booking.returnToShop(false, MotoGoRepository.currentTimeLabel());
            persistUpdate("Motorcycle set back to At shop (booking still confirmed).");
        });

        btnBookingDetails.setOnClickListener(v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).openManageBooking(booking.getId());
            }
        });

        refreshTracker();
    }

    private void persistUpdate(String successMessage) {
        refreshTracker();
        MotoGoRepository.updateBooking(booking, new MotoGoRepository.Callback<Booking>() {
            @Override
            public void onSuccess(Booking updated) {
                if (!isAdded()) {
                    return;
                }
                booking = updated;
                refreshTracker();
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

    @Override
    public void onResume() {
        super.onResume();
        if (booking != null && trackerMapView != null) {
            refreshTracker();
        }
    }

    private void refreshTracker() {
        tvSubtitle.setText("Booking #" + booking.getId() + " \u2022 " + booking.getTrackerCode());
        trackerMapView.setBooking(booking);

        boolean withRider = booking.isWithRider();
        boolean pending = Booking.STATUS_PENDING.equals(booking.getStatus());
        boolean confirmed = Booking.STATUS_CONFIRMED.equals(booking.getStatus());
        boolean completed = Booking.STATUS_COMPLETED.equals(booking.getStatus());
        boolean cancelled = Booking.STATUS_CANCELLED.equals(booking.getStatus());

        if (withRider) {
            tvLiveBadge.setText(R.string.live_tracking_badge);
            tvLiveBadge.setBackgroundResource(R.drawable.bg_badge_completed);
            tvLiveBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.completed_text));
        } else {
            tvLiveBadge.setText(R.string.parked_at_shop_badge);
            tvLiveBadge.setBackgroundResource(R.drawable.bg_badge_confirmed);
            tvLiveBadge.setTextColor(ContextCompat.getColor(requireContext(), R.color.confirmed_text));
        }

        tvCurrentArea.setText(booking.getCurrentLocationLabel());
        tvCoordinates.setText(booking.getCoordinatesText());
        tvDistance.setText(booking.getDistanceLabel());
        tvLastUpdated.setText(booking.getLastUpdated());
        btnRefreshLocation.setVisibility(withRider ? View.VISIBLE : View.GONE);

        tvBikeName.setText(booking.getMotorcycleName());
        tvShopAndDates.setText(booking.getShopName() + " \u2022 " + booking.getDateRange());
        BookingAdapter.styleStatusBadge(requireContext(), tvBookingStatus, booking.getStatus());

        tvRiderName.setText(booking.getRiderName());
        tvRiderId.setText(booking.getRiderId() + " (" + booking.getTrackerCode() + ")");
        BookingAdapter.styleStatusBadge(requireContext(), tvCustodyBadge, booking.getTrackerState());

        styleStep(tvStepBooked, true, false,
                getString(R.string.step_booked) + " (" + booking.getPickupDate() + ")");
        styleStep(tvStepConfirmed, confirmed || completed, pending,
                cancelled ? "Booking cancelled" : getString(R.string.step_confirmed));
        String releaseExtra = booking.getReleasedAt().isEmpty()
                ? "" : " (" + booking.getReleasedAt() + ")";
        styleStep(tvStepReleased, withRider || completed, confirmed && !withRider,
                getString(R.string.step_released) + releaseExtra);
        String returnExtra = booking.getReturnedAt().isEmpty()
                ? "" : " (" + booking.getReturnedAt() + ")";
        styleStep(tvStepReturned, completed, withRider,
                getString(R.string.step_returned) + returnExtra);

        llCustodyCard.setVisibility(isShopOwner ? View.VISIBLE : View.GONE);
        if (isShopOwner) {
            btnAcceptBooking.setVisibility(pending ? View.VISIBLE : View.GONE);
            btnReleaseToRider.setVisibility(confirmed && !withRider ? View.VISIBLE : View.GONE);
            btnMarkReturned.setVisibility(withRider ? View.VISIBLE : View.GONE);
            btnSetAtShop.setVisibility(withRider ? View.VISIBLE : View.GONE);

            if (withRider) {
                tvCustodyNote.setText("Currently WITH " + booking.getRiderName()
                        + " (" + booking.getRiderId() + "). Live GPS tracking is active.");
            } else if (confirmed) {
                tvCustodyNote.setText("Currently AT SHOP. Release this motorcycle when "
                        + booking.getRiderName() + " picks it up to begin tracking.");
            } else if (pending) {
                tvCustodyNote.setText("Accept this booking first before releasing the motorcycle "
                        + "to " + booking.getRiderName() + ".");
            } else if (completed) {
                tvCustodyNote.setText("Returned to the shop. This rental is completed.");
            } else {
                tvCustodyNote.setText("This booking was cancelled. Motorcycle remains at the shop.");
            }
        }
    }

    private void styleStep(TextView view, boolean done, boolean activeNext, String label) {
        String prefix;
        int color;
        if (done) {
            prefix = "\u2713  ";
            color = ContextCompat.getColor(requireContext(), R.color.moto_green_dark);
        } else if (activeNext) {
            prefix = "\u25CF  ";
            color = ContextCompat.getColor(requireContext(), R.color.completed_text);
        } else {
            prefix = "\u25CB  ";
            color = ContextCompat.getColor(requireContext(), R.color.text_muted);
        }
        view.setText(prefix + label);
        view.setTextColor(color);
    }

    @Override
    public int getNavTabIndex() {
        return isShopOwner ? BottomNav.SHOP_TRACKER : BottomNav.CUSTOMER_BOOKINGS;
    }
}
