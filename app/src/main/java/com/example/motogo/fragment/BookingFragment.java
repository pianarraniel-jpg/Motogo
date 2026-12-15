package com.example.motogo.fragment;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.motogo.CustomerHomeActivity;
import com.example.motogo.R;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Booking;
import com.example.motogo.model.Motorcycle;
import com.example.motogo.model.UserProfile;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

/**
 * Booking form hosted inside the global customer shell, saving bookings directly to Supabase.
 */
public class BookingFragment extends Fragment implements NavTabAware {

    private static final String ARG_MOTORCYCLE_ID = "arg_motorcycle_id";

    private final Calendar pickup = Calendar.getInstance();
    private final Calendar returnDate = Calendar.getInstance();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM d, yyyy", Locale.US);

    private Motorcycle motorcycle;
    private int days;
    private int rentalFee;
    private int deposit;
    private int total;

    private EditText etRiderName;
    private TextView tvPickupDate;
    private TextView tvReturnDate;
    private TextView tvPricePerDay;
    private TextView tvDays;
    private TextView tvRentalLabel;
    private TextView tvRental;
    private TextView tvDeposit;
    private TextView tvTotal;
    private Button btnConfirmBooking;

    public static BookingFragment newInstance(int motorcycleId) {
        Bundle args = new Bundle();
        args.putInt(ARG_MOTORCYCLE_ID, motorcycleId);
        BookingFragment fragment = new BookingFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_booking, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        int motorcycleId = getArguments() != null ? getArguments().getInt(ARG_MOTORCYCLE_ID, -1) : -1;
        motorcycle = MotoGoRepository.findMotorcycle(motorcycleId);
        if (motorcycle == null) {
            Toast.makeText(requireContext(), "Motorcycle not found.", Toast.LENGTH_SHORT).show();
            if (getActivity() instanceof CustomerHomeActivity) {
                ((CustomerHomeActivity) getActivity()).navigateBack();
            }
            return;
        }

        returnDate.setTime(pickup.getTime());
        returnDate.add(Calendar.DAY_OF_YEAR, 2);

        TextView tvBikeName = view.findViewById(R.id.tvBikeName);
        TextView tvShopName = view.findViewById(R.id.tvShopName);
        etRiderName = view.findViewById(R.id.etRiderName);
        tvPickupDate = view.findViewById(R.id.tvPickupDate);
        tvReturnDate = view.findViewById(R.id.tvReturnDate);
        tvPricePerDay = view.findViewById(R.id.tvPricePerDay);
        tvDays = view.findViewById(R.id.tvDays);
        tvRentalLabel = view.findViewById(R.id.tvRentalLabel);
        tvRental = view.findViewById(R.id.tvRental);
        tvDeposit = view.findViewById(R.id.tvDeposit);
        tvTotal = view.findViewById(R.id.tvTotal);
        TextView btnBack = view.findViewById(R.id.btnBack);
        btnConfirmBooking = view.findViewById(R.id.btnConfirmBooking);

        tvBikeName.setText(motorcycle.getName());
        tvShopName.setText(motorcycle.getShopName() + " \u2022 " + motorcycle.getLocation());
        if (MotoGoRepository.currentProfile != null) {
            etRiderName.setText(MotoGoRepository.currentProfile.name);
        }

        tvPickupDate.setOnClickListener(v -> showDatePicker(true));
        tvReturnDate.setOnClickListener(v -> showDatePicker(false));
        btnBack.setOnClickListener(v -> {
            if (getActivity() instanceof CustomerHomeActivity) {
                ((CustomerHomeActivity) getActivity()).navigateBack();
            }
        });
        btnConfirmBooking.setOnClickListener(v -> confirmBooking());

        updateSummary();
    }

    private void showDatePicker(final boolean isPickupDate) {
        Calendar target = isPickupDate ? pickup : returnDate;
        DatePickerDialog dialog = new DatePickerDialog(requireContext(),
                (picker, year, month, dayOfMonth) -> {
                    Calendar chosen = Calendar.getInstance();
                    chosen.set(year, month, dayOfMonth);

                    if (isPickupDate) {
                        pickup.set(year, month, dayOfMonth);
                        Calendar minimumReturn = (Calendar) pickup.clone();
                        minimumReturn.add(Calendar.DAY_OF_YEAR, 1);
                        if (returnDate.before(minimumReturn)) {
                            returnDate.setTime(minimumReturn.getTime());
                        }
                    } else {
                        Calendar minimumReturn = (Calendar) pickup.clone();
                        minimumReturn.add(Calendar.DAY_OF_YEAR, 1);
                        if (chosen.before(minimumReturn)) {
                            Toast.makeText(requireContext(),
                                    "Return date must be after the pickup date.",
                                    Toast.LENGTH_SHORT).show();
                            return;
                        }
                        returnDate.set(year, month, dayOfMonth);
                    }
                    updateSummary();
                },
                target.get(Calendar.YEAR), target.get(Calendar.MONTH),
                target.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
        dialog.show();
    }

    private void updateSummary() {
        days = MotoGoRepository.daysBetween(pickup, returnDate);
        rentalFee = motorcycle.getPricePerDay() * days;
        deposit = motorcycle.getSecurityDeposit();
        total = rentalFee + deposit;

        tvPickupDate.setText(dateFormat.format(pickup.getTime()));
        tvReturnDate.setText(dateFormat.format(returnDate.getTime()));
        tvPricePerDay.setText(MotoGoRepository.peso(motorcycle.getPricePerDay()));
        tvDays.setText(String.valueOf(days));
        tvRentalLabel.setText("Rental fee (" + MotoGoRepository.peso(motorcycle.getPricePerDay())
                + " \u00D7 " + days + " days)");
        tvRental.setText(MotoGoRepository.peso(rentalFee));
        tvDeposit.setText(MotoGoRepository.peso(deposit));
        tvTotal.setText(MotoGoRepository.peso(total));
    }

    private void confirmBooking() {
        String riderName = etRiderName.getText().toString().trim();
        if (riderName.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter the rider name.",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        UserProfile profile = MotoGoRepository.currentProfile;
        Booking draft = new Booking(0,
                motorcycle.getName(),
                motorcycle.getShopName(),
                dateFormat.format(pickup.getTime()),
                dateFormat.format(returnDate.getTime()),
                days,
                rentalFee,
                deposit,
                total,
                Booking.STATUS_PENDING);
        draft.setMotorcycleId(motorcycle.getId());
        draft.setRiderName(riderName);
        if (profile != null) {
            draft.setRiderUserId(profile.id);
            draft.setRiderId(profile.riderCode);
        } else {
            draft.setRiderId("USR-" + (Math.abs(riderName.hashCode()) % 900 + 100));
        }
        draft.setLastUpdated(MotoGoRepository.currentTimeLabel());

        btnConfirmBooking.setEnabled(false);
        btnConfirmBooking.setText("Submitting...");

        MotoGoRepository.createBooking(draft, new MotoGoRepository.Callback<Booking>() {
            @Override
            public void onSuccess(Booking saved) {
                if (!isAdded()) {
                    return;
                }
                btnConfirmBooking.setEnabled(true);
                btnConfirmBooking.setText(R.string.confirm_booking);
                Toast.makeText(requireContext(), "Booking request sent. Tracker "
                        + saved.getTrackerCode() + " created.", Toast.LENGTH_SHORT).show();
                if (getActivity() instanceof CustomerHomeActivity) {
                    ((CustomerHomeActivity) getActivity()).openConfirmation(saved.getId());
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                btnConfirmBooking.setEnabled(true);
                btnConfirmBooking.setText(R.string.confirm_booking);
                Toast.makeText(requireContext(), "Booking failed: " + message,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.CUSTOMER_HOME;
    }
}
