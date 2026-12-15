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
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Motorcycle;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;

/**
 * Shows all details of one motorcycle inside the global customer host.
 */
public class MotorcycleDetailsFragment extends Fragment implements NavTabAware {

    private static final String ARG_MOTORCYCLE_ID = "arg_motorcycle_id";

    public static MotorcycleDetailsFragment newInstance(int motorcycleId) {
        Bundle args = new Bundle();
        args.putInt(ARG_MOTORCYCLE_ID, motorcycleId);
        MotorcycleDetailsFragment fragment = new MotorcycleDetailsFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_details, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        int motorcycleId = getArguments() != null ? getArguments().getInt(ARG_MOTORCYCLE_ID, -1) : -1;
        Motorcycle motorcycle = MotoGoRepository.findMotorcycle(motorcycleId);
        if (motorcycle == null) {
            Toast.makeText(requireContext(), "Motorcycle not found.", Toast.LENGTH_SHORT).show();
            if (getActivity() instanceof CustomerHomeActivity) {
                ((CustomerHomeActivity) getActivity()).navigateBack();
            }
            return;
        }

        TextView tvName = view.findViewById(R.id.tvName);
        TextView tvPrice = view.findViewById(R.id.tvPrice);
        TextView tvTypeBadge = view.findViewById(R.id.tvTypeBadge);
        TextView tvEngine = view.findViewById(R.id.tvEngine);
        TextView tvTransmission = view.findViewById(R.id.tvTransmission);
        TextView tvFuel = view.findViewById(R.id.tvFuel);
        TextView tvLocation = view.findViewById(R.id.tvLocation);
        TextView tvRating = view.findViewById(R.id.tvRating);
        TextView tvShop = view.findViewById(R.id.tvShop);
        TextView tvDescription = view.findViewById(R.id.tvDescription);
        TextView tvDeposit = view.findViewById(R.id.tvDeposit);
        TextView btnBack = view.findViewById(R.id.btnBack);
        Button btnBookNow = view.findViewById(R.id.btnBookNow);

        tvName.setText(motorcycle.getName());
        tvPrice.setText(MotoGoRepository.peso(motorcycle.getPricePerDay()) + " /day");
        tvTypeBadge.setText(motorcycle.getType());
        tvEngine.setText(motorcycle.getEngineCc());
        tvTransmission.setText(motorcycle.getTransmission());
        tvFuel.setText(motorcycle.getFuelType());
        tvLocation.setText(motorcycle.getLocation());
        tvRating.setText("\u2605 " + motorcycle.getRatingText());
        tvShop.setText(motorcycle.getShopName());
        tvDescription.setText(motorcycle.getDescription());
        tvDeposit.setText("Security deposit: " + MotoGoRepository.peso(motorcycle.getSecurityDeposit()));

        btnBack.setOnClickListener(v -> {
            if (getActivity() instanceof CustomerHomeActivity) {
                ((CustomerHomeActivity) getActivity()).navigateBack();
            }
        });

        btnBookNow.setOnClickListener(v -> {
            if (getActivity() instanceof CustomerHomeActivity) {
                ((CustomerHomeActivity) getActivity()).openBookingForm(motorcycle.getId());
            }
        });
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.CUSTOMER_HOME;
    }
}
