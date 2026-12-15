package com.example.motogo.fragment;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.motogo.R;
import com.example.motogo.ShopOwnerActivity;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Motorcycle;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;

/**
 * Full-screen motorcycle listing form for shop owners, publishing directly to Supabase.
 */
public class AddMotorcycleFragment extends Fragment implements NavTabAware {

    private String selectedType = "Scooter";
    private String selectedTransmission = "Automatic";

    private TextView chipTypeScooter;
    private TextView chipTypeMaxi;
    private TextView chipTypeSport;
    private TextView chipTransAuto;
    private TextView chipTransManual;
    private EditText etMotoName;
    private EditText etEngineCc;
    private EditText etFuelType;
    private EditText etPricePerDay;
    private EditText etDeposit;
    private EditText etShopName;
    private EditText etLocation;
    private EditText etDescription;
    private Button btnPublishMotorcycle;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_add_motorcycle, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        chipTypeScooter = view.findViewById(R.id.chipTypeScooter);
        chipTypeMaxi = view.findViewById(R.id.chipTypeMaxi);
        chipTypeSport = view.findViewById(R.id.chipTypeSport);
        chipTransAuto = view.findViewById(R.id.chipTransAuto);
        chipTransManual = view.findViewById(R.id.chipTransManual);
        etMotoName = view.findViewById(R.id.etMotoName);
        etEngineCc = view.findViewById(R.id.etEngineCc);
        etFuelType = view.findViewById(R.id.etFuelType);
        etPricePerDay = view.findViewById(R.id.etPricePerDay);
        etDeposit = view.findViewById(R.id.etDeposit);
        etShopName = view.findViewById(R.id.etShopName);
        etLocation = view.findViewById(R.id.etLocation);
        etDescription = view.findViewById(R.id.etDescription);
        btnPublishMotorcycle = view.findViewById(R.id.btnPublishMotorcycle);

        if (MotoGoRepository.currentProfile != null) {
            if (!MotoGoRepository.currentProfile.shopName.isEmpty()) {
                etShopName.setText(MotoGoRepository.currentProfile.shopName);
            }
            if (!MotoGoRepository.currentProfile.address.isEmpty()) {
                etLocation.setText(MotoGoRepository.currentProfile.address);
            }
        }

        view.findViewById(R.id.btnBack).setOnClickListener(v -> {
            if (getActivity() instanceof ShopOwnerActivity) {
                ((ShopOwnerActivity) getActivity()).navigateBack();
            }
        });

        chipTypeScooter.setOnClickListener(v -> selectType("Scooter"));
        chipTypeMaxi.setOnClickListener(v -> selectType("Maxi Scooter"));
        chipTypeSport.setOnClickListener(v -> selectType("Sport"));

        chipTransAuto.setOnClickListener(v -> selectTransmission("Automatic"));
        chipTransManual.setOnClickListener(v -> selectTransmission("Manual"));

        btnPublishMotorcycle.setOnClickListener(v -> publishListing());

        updateChips();
    }

    private void selectType(String type) {
        selectedType = type;
        updateChips();
    }

    private void selectTransmission(String transmission) {
        selectedTransmission = transmission;
        updateChips();
    }

    private void updateChips() {
        styleChip(chipTypeScooter, "Scooter".equals(selectedType));
        styleChip(chipTypeMaxi, "Maxi Scooter".equals(selectedType));
        styleChip(chipTypeSport, "Sport".equals(selectedType));

        styleChip(chipTransAuto, "Automatic".equals(selectedTransmission));
        styleChip(chipTransManual, "Manual".equals(selectedTransmission));
    }

    private void styleChip(TextView chip, boolean selected) {
        if (selected) {
            chip.setBackgroundResource(R.drawable.bg_pill_green);
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.moto_green_dark));
        } else {
            chip.setBackgroundResource(R.drawable.bg_card);
            chip.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_muted));
        }
    }

    private void publishListing() {
        String name = etMotoName.getText().toString().trim();
        String engineCc = etEngineCc.getText().toString().trim();
        String fuelType = etFuelType.getText().toString().trim();
        String priceText = etPricePerDay.getText().toString().trim();
        String depositText = etDeposit.getText().toString().trim();
        String shopName = etShopName.getText().toString().trim();
        String location = etLocation.getText().toString().trim();
        String description = etDescription.getText().toString().trim();

        if (TextUtils.isEmpty(name)) {
            Toast.makeText(requireContext(), "Please enter the motorcycle name.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(priceText)) {
            Toast.makeText(requireContext(), "Please enter the daily rental price.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        int pricePerDay;
        int deposit = 1000;
        try {
            pricePerDay = Integer.parseInt(priceText);
            if (!depositText.isEmpty()) {
                deposit = Integer.parseInt(depositText);
            }
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), "Please enter valid numeric amounts.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (pricePerDay <= 0) {
            Toast.makeText(requireContext(), "Daily price must be greater than 0.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(shopName)) {
            Toast.makeText(requireContext(), "Please enter your shop name.",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(engineCc)) {
            engineCc = "125cc";
        }
        if (TextUtils.isEmpty(fuelType)) {
            fuelType = "Gasoline";
        }
        if (TextUtils.isEmpty(location)) {
            location = "Naga City";
        }
        if (TextUtils.isEmpty(description)) {
            description = "Well-maintained " + name + " ready for rent.";
        }

        Motorcycle draft = new Motorcycle(
                0,
                name,
                selectedType,
                engineCc,
                selectedTransmission,
                fuelType,
                location,
                shopName,
                description,
                pricePerDay,
                Math.max(deposit, 0),
                4.8
        );

        btnPublishMotorcycle.setEnabled(false);
        btnPublishMotorcycle.setText("Publishing...");

        MotoGoRepository.createMotorcycle(draft, new MotoGoRepository.Callback<Motorcycle>() {
            @Override
            public void onSuccess(Motorcycle saved) {
                if (!isAdded()) {
                    return;
                }
                btnPublishMotorcycle.setEnabled(true);
                btnPublishMotorcycle.setText(R.string.publish_motorcycle);
                Toast.makeText(requireContext(), saved.getName() + " listed successfully!",
                        Toast.LENGTH_SHORT).show();
                if (getActivity() instanceof ShopOwnerActivity) {
                    ((ShopOwnerActivity) getActivity()).navigateBack();
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                btnPublishMotorcycle.setEnabled(true);
                btnPublishMotorcycle.setText(R.string.publish_motorcycle);
                Toast.makeText(requireContext(), "Failed to publish: " + message,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.SHOP_DASHBOARD;
    }
}
