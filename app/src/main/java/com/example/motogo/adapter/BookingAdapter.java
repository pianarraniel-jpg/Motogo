package com.example.motogo.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.motogo.R;
import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Booking;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Shows booking cards in a ListView. Each status has its own badge colour.
 */
public class BookingAdapter extends BaseAdapter {

    private final LayoutInflater inflater;
    private final Context context;
    private final List<Booking> bookings = new ArrayList<>();

    public BookingAdapter(Context context, List<Booking> source) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.bookings.addAll(source);
    }

    /** Puts the newest booking first. */
    public static List<Booking> newestFirst(List<Booking> source) {
        List<Booking> copy = new ArrayList<>(source);
        Collections.sort(copy, (first, second) -> Integer.compare(second.getId(), first.getId()));
        return copy;
    }

    /** Badge background and text colour for a booking status. */
    public static void styleStatusBadge(Context context, TextView view, String status) {
        int background;
        int textColor;
        if (Booking.STATUS_CONFIRMED.equals(status)) {
            background = R.drawable.bg_badge_confirmed;
            textColor = R.color.confirmed_text;
        } else if (Booking.STATUS_COMPLETED.equals(status)) {
            background = R.drawable.bg_badge_completed;
            textColor = R.color.completed_text;
        } else if (Booking.STATUS_CANCELLED.equals(status)) {
            background = R.drawable.bg_badge_cancelled;
            textColor = R.color.cancelled_text;
        } else if (Booking.TRACK_WITH_RIDER.equals(status)) {
            background = R.drawable.bg_badge_completed;
            textColor = R.color.completed_text;
        } else if (Booking.TRACK_AT_SHOP.equals(status)) {
            background = R.drawable.bg_badge_confirmed;
            textColor = R.color.confirmed_text;
        } else {
            background = R.drawable.bg_badge_pending;
            textColor = R.color.pending_text;
        }
        view.setBackgroundResource(background);
        view.setTextColor(ContextCompat.getColor(context, textColor));
        view.setText(status);
    }

    @Override
    public int getCount() {
        return bookings.size();
    }

    @Override
    public Booking getItem(int position) {
        return bookings.get(position);
    }

    @Override
    public long getItemId(int position) {
        return getItem(position).getId();
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_booking, parent, false);
            holder = new ViewHolder();
            holder.name = convertView.findViewById(R.id.tvBookingName);
            holder.status = convertView.findViewById(R.id.tvBookingStatus);
            holder.dates = convertView.findViewById(R.id.tvBookingDates);
            holder.shop = convertView.findViewById(R.id.tvBookingShop);
            holder.price = convertView.findViewById(R.id.tvBookingPrice);
            holder.tracker = convertView.findViewById(R.id.tvBookingTracker);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Booking booking = getItem(position);
        holder.name.setText(booking.getMotorcycleName());
        holder.dates.setText(booking.getDateRange() + "  \u2022  " + dayLabel(booking.getDays()));
        holder.shop.setText(booking.getShopName() + "  \u2022  " + booking.getRiderName());
        holder.price.setText(MotoGoRepository.peso(booking.getTotal()));
        holder.tracker.setText(booking.getTrackerState() + "  \u2022  "
                + booking.getCurrentLocationLabel());
        styleStatusBadge(context, holder.status, booking.getStatus());
        return convertView;
    }

    /** Example: "1 day", "3 days". */
    private static String dayLabel(int days) {
        return days == 1 ? "1 day" : days + " days";
    }

    private static class ViewHolder {
        TextView name;
        TextView status;
        TextView dates;
        TextView shop;
        TextView price;
        TextView tracker;
    }
}
