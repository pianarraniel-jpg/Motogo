package com.example.motogo.adapter;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.motogo.R;
import com.example.motogo.ui.DetailRow;

import java.util.ArrayList;
import java.util.List;

/** Shows {@link DetailRow} cards in a ListView. */
public class DetailRowAdapter extends BaseAdapter {

    private final LayoutInflater inflater;
    private final Context context;
    private final List<DetailRow> rows = new ArrayList<>();

    public DetailRowAdapter(Context context, List<DetailRow> source) {
        this.context = context;
        this.inflater = LayoutInflater.from(context);
        this.rows.addAll(source);
    }

    @Override
    public int getCount() {
        return rows.size();
    }

    @Override
    public DetailRow getItem(int position) {
        return rows.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_detail_row, parent, false);
            holder = new ViewHolder();
            holder.icon = convertView.findViewById(R.id.imgRowIcon);
            holder.title = convertView.findViewById(R.id.tvRowTitle);
            holder.meta = convertView.findViewById(R.id.tvRowMeta);
            holder.value = convertView.findViewById(R.id.tvRowValue);
            holder.badge = convertView.findViewById(R.id.tvRowBadge);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        DetailRow row = getItem(position);
        holder.icon.setBackgroundResource(row.getIconBackground());
        holder.icon.setImageResource(row.getIconRes());
        holder.icon.setImageTintList(ColorStateList.valueOf(
                ContextCompat.getColor(context, row.getIconTint())));
        holder.title.setText(row.getTitle());

        holder.meta.setText(row.getMeta());
        holder.meta.setVisibility(row.getMeta().isEmpty() ? View.GONE : View.VISIBLE);

        holder.value.setText(row.getValue());
        holder.value.setVisibility(row.getValue().isEmpty() ? View.GONE : View.VISIBLE);

        if (row.getBadge() == null) {
            holder.badge.setVisibility(View.GONE);
        } else {
            holder.badge.setVisibility(View.VISIBLE);
            BookingAdapter.styleStatusBadge(context, holder.badge, row.getBadge());
        }
        return convertView;
    }

    private static class ViewHolder {
        ImageView icon;
        TextView title;
        TextView meta;
        TextView value;
        TextView badge;
    }
}
