package com.example.motogo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import com.example.motogo.R;
import com.example.motogo.model.Booking;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays per-user tracked motorcycles for the shop owner, with quick Track and Custody buttons.
 */
public class TrackerBookingAdapter extends BaseAdapter {

    public interface Listener {
        void onTrackClick(Booking booking);

        void onCustodyActionClick(Booking booking);
    }

    private final Context context;
    private final LayoutInflater inflater;
    private final List<Booking> items = new ArrayList<>();
    private final Listener listener;

    public TrackerBookingAdapter(Context context, List<Booking> source, Listener listener) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.items.addAll(source);
        this.listener = listener;
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public Booking getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_tracker_booking, parent, false);
            holder = new ViewHolder();
            holder.rider = convertView.findViewById(R.id.tvTrackerRider);
            holder.bike = convertView.findViewById(R.id.tvTrackerBike);
            holder.custody = convertView.findViewById(R.id.tvTrackerCustody);
            holder.location = convertView.findViewById(R.id.tvTrackerLocation);
            holder.btnTrack = convertView.findViewById(R.id.btnTrackLocation);
            holder.btnCustody = convertView.findViewById(R.id.btnCustodyToggle);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Booking booking = getItem(position);
        holder.rider.setText(booking.getRiderName() + "  \u2022  " + booking.getRiderId());
        holder.bike.setText(booking.getMotorcycleName() + "  \u2022  #" + booking.getId()
                + " (" + booking.getStatus() + ")");
        BookingAdapter.styleStatusBadge(context, holder.custody, booking.getTrackerState());

        if (booking.isWithRider()) {
            holder.location.setText(booking.getCurrentLocationLabel()
                    + "  \u2022  " + booking.getDistanceLabel());
        } else {
            holder.location.setText("At " + booking.getCurrentLocationLabel());
        }

        holder.btnTrack.setOnClickListener(view -> listener.onTrackClick(booking));

        boolean pending = Booking.STATUS_PENDING.equals(booking.getStatus());
        boolean confirmed = Booking.STATUS_CONFIRMED.equals(booking.getStatus());
        boolean withRider = booking.isWithRider();

        if (withRider) {
            holder.btnCustody.setVisibility(View.VISIBLE);
            holder.btnCustody.setText(R.string.mark_returned);
            holder.btnCustody.setOnClickListener(view -> listener.onCustodyActionClick(booking));
        } else if (confirmed) {
            holder.btnCustody.setVisibility(View.VISIBLE);
            holder.btnCustody.setText(R.string.release_to_rider);
            holder.btnCustody.setOnClickListener(view -> listener.onCustodyActionClick(booking));
        } else if (pending) {
            holder.btnCustody.setVisibility(View.VISIBLE);
            holder.btnCustody.setText(R.string.accept_booking);
            holder.btnCustody.setOnClickListener(view -> listener.onCustodyActionClick(booking));
        } else {
            holder.btnCustody.setVisibility(View.GONE);
        }

        return convertView;
    }

    private static class ViewHolder {
        TextView rider;
        TextView bike;
        TextView custody;
        TextView location;
        Button btnTrack;
        Button btnCustody;
    }
}
