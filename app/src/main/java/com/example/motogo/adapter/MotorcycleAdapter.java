package com.example.motogo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import com.example.motogo.R;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Motorcycle;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Shows motorcycle cards in a ListView. A search text filters the list.
 */
public class MotorcycleAdapter extends BaseAdapter {

    public interface OnDetailsClickListener {
        void onDetailsClick(Motorcycle motorcycle);
    }

    private final LayoutInflater inflater;
    private final List<Motorcycle> allMotorcycles = new ArrayList<>();
    private final List<Motorcycle> visibleMotorcycles = new ArrayList<>();
    private final OnDetailsClickListener listener;
    private String query = "";

    public MotorcycleAdapter(Context context, List<Motorcycle> motorcycles,
                             OnDetailsClickListener listener) {
        this.inflater = LayoutInflater.from(context);
        this.listener = listener;
        this.allMotorcycles.addAll(motorcycles);
        this.visibleMotorcycles.addAll(motorcycles);
    }

    /** Replaces items after a live Supabase fetch while keeping the active search filter. */
    public void setItems(List<Motorcycle> motorcycles) {
        allMotorcycles.clear();
        allMotorcycles.addAll(motorcycles);
        filter(query);
    }

    /** Filters the list by name, type, location or engine size. */
    public void filter(String text) {
        query = text == null ? "" : text.trim().toLowerCase(Locale.US);
        visibleMotorcycles.clear();
        for (Motorcycle motorcycle : allMotorcycles) {
            String haystack = (motorcycle.getName() + " " + motorcycle.getType() + " "
                    + motorcycle.getLocation() + " " + motorcycle.getEngineCc())
                    .toLowerCase(Locale.US);
            if (query.isEmpty() || haystack.contains(query)) {
                visibleMotorcycles.add(motorcycle);
            }
        }
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return visibleMotorcycles.size();
    }

    @Override
    public Motorcycle getItem(int position) {
        return visibleMotorcycles.get(position);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_motorcycle, parent, false);
            holder = new ViewHolder();
            holder.name = convertView.findViewById(R.id.tvName);
            holder.subtitle = convertView.findViewById(R.id.tvSubtitle);
            holder.price = convertView.findViewById(R.id.tvPrice);
            holder.rating = convertView.findViewById(R.id.tvRating);
            holder.location = convertView.findViewById(R.id.tvLocation);
            holder.detailsButton = convertView.findViewById(R.id.btnDetails);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        final Motorcycle motorcycle = getItem(position);
        holder.name.setText(motorcycle.getName());
        holder.subtitle.setText(motorcycle.getEngineAndTransmission());
        holder.price.setText(MotoGoRepository.peso(motorcycle.getPricePerDay()) + " /day");
        holder.rating.setText("\u2605 " + motorcycle.getRatingText());
        holder.location.setText(motorcycle.getLocation());
        holder.detailsButton.setOnClickListener(view -> {
            if (listener != null) {
                listener.onDetailsClick(motorcycle);
            }
        });
        return convertView;
    }

    private static class ViewHolder {
        TextView name;
        TextView subtitle;
        TextView price;
        TextView rating;
        TextView location;
        Button detailsButton;
    }
}
