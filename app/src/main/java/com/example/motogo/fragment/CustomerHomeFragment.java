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
import androidx.fragment.app.Fragment;

import com.example.motogo.CustomerHomeActivity;
import com.example.motogo.R;
import com.example.motogo.adapter.MotorcycleAdapter;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Motorcycle;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;

import java.util.List;

/**
 * Customer home content: search bar and live list of available motorcycles from Supabase.
 */
public class CustomerHomeFragment extends Fragment implements NavTabAware {

    private MotorcycleAdapter adapter;
    private TextView tvEmpty;
    private TextView tvCount;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.activity_customer_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        tvEmpty = view.findViewById(R.id.tvEmpty);
        tvCount = view.findViewById(R.id.tvCount);
        TextView tvGreeting = view.findViewById(R.id.tvGreeting);
        EditText etSearch = view.findViewById(R.id.etSearch);
        ListView listMotorcycles = view.findViewById(R.id.listMotorcycles);
        TextView btnLogout = view.findViewById(R.id.btnLogout);

        if (MotoGoRepository.currentProfile != null && !MotoGoRepository.currentProfile.name.isEmpty()) {
            String firstName = MotoGoRepository.currentProfile.name.trim().split("\\s+")[0];
            tvGreeting.setText("Hi, " + firstName + "!");
        }

        adapter = new MotorcycleAdapter(requireContext(), MotoGoRepository.MOTORCYCLES, motorcycle -> {
            if (getActivity() instanceof CustomerHomeActivity) {
                ((CustomerHomeActivity) getActivity()).openMotorcycleDetails(motorcycle.getId());
            }
        });
        listMotorcycles.setAdapter(adapter);
        updateEmptyState();

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
                // Not needed.
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                adapter.filter(text.toString());
                updateEmptyState();
            }

            @Override
            public void afterTextChanged(Editable text) {
                // Not needed.
            }
        });

        btnLogout.setOnClickListener(v -> {
            if (getActivity() instanceof CustomerHomeActivity) {
                ((CustomerHomeActivity) getActivity()).logout();
            }
        });

        loadMotorcycles();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (adapter != null) {
            loadMotorcycles();
        }
    }

    private void loadMotorcycles() {
        MotoGoRepository.fetchMotorcycles(new MotoGoRepository.Callback<List<Motorcycle>>() {
            @Override
            public void onSuccess(List<Motorcycle> result) {
                if (!isAdded()) {
                    return;
                }
                adapter.setItems(result);
                updateEmptyState();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) {
                    return;
                }
                updateEmptyState();
                Toast.makeText(requireContext(), "Unable to load motorcycles: " + message,
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void updateEmptyState() {
        int count = adapter.getCount();
        tvEmpty.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
        tvCount.setText(count == 1 ? "1 bike" : count + " bikes");
    }

    @Override
    public int getNavTabIndex() {
        return BottomNav.CUSTOMER_HOME;
    }
}
