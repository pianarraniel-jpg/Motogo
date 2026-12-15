package com.example.motogo.ui;

import android.app.Activity;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.motogo.R;

/**
 * Component controller for the single global bottom navigation bar hosted by
 * {@link com.example.motogo.BaseNavHostActivity}. Only icon/label active colors change
 * when switching content; the bar itself stays completely stationary.
 */
public final class BottomNav {

    /** Tab positions of the customer bar. */
    public static final int CUSTOMER_HOME = 0;
    public static final int CUSTOMER_BOOKINGS = 1;
    public static final int CUSTOMER_PROFILE = 2;

    /** Tab positions of the shop owner bar. */
    public static final int SHOP_DASHBOARD = 0;
    public static final int SHOP_BOOKINGS = 1;
    public static final int SHOP_REQUESTS = 2;
    public static final int SHOP_TRACKER = 3;
    public static final int SHOP_PROFILE = 4;

    /** Tab positions of the admin bar. */
    public static final int ADMIN_DASHBOARD = 0;
    public static final int ADMIN_USERS = 1;
    public static final int ADMIN_BOOKINGS = 2;
    public static final int ADMIN_PROFILE = 3;

    private static final int[] ITEM_IDS = {
            R.id.navItem1, R.id.navItem2, R.id.navItem3, R.id.navItem4, R.id.navItem5
    };
    private static final int[] ICON_IDS = {
            R.id.imgNav1, R.id.imgNav2, R.id.imgNav3, R.id.imgNav4, R.id.imgNav5
    };
    private static final int[] LABEL_IDS = {
            R.id.tvNav1, R.id.tvNav2, R.id.tvNav3, R.id.tvNav4, R.id.tvNav5
    };

    /** One tab of the global bar. */
    public static final class Tab {
        private final int icon;
        private final String label;
        private final Runnable action;

        public Tab(int icon, String label, Runnable action) {
            this.icon = icon;
            this.label = label;
            this.action = action;
        }
    }

    private BottomNav() {
        // No instances.
    }

    /** Binds icons, labels, and click listeners once on the global nav bar. */
    public static void bind(Activity activity, int activeIndex, Tab... tabs) {
        for (int index = 0; index < ITEM_IDS.length; index++) {
            View item = activity.findViewById(ITEM_IDS[index]);
            if (item == null) {
                continue;
            }
            if (index >= tabs.length) {
                item.setVisibility(View.GONE);
                continue;
            }

            item.setVisibility(View.VISIBLE);
            Tab tab = tabs[index];
            ImageView icon = activity.findViewById(ICON_IDS[index]);
            TextView label = activity.findViewById(LABEL_IDS[index]);

            icon.setImageResource(tab.icon);
            label.setText(tab.label);
            item.setOnClickListener(view -> tab.action.run());
        }
        setActive(activity, activeIndex);
    }

    /** Highlights the active tab in place without redrawing or animating the navbar. */
    public static void setActive(Activity activity, int activeIndex) {
        int activeColor = ContextCompat.getColor(activity, R.color.moto_green);
        int mutedColor = ContextCompat.getColor(activity, R.color.text_muted);

        for (int index = 0; index < ITEM_IDS.length; index++) {
            View item = activity.findViewById(ITEM_IDS[index]);
            if (item == null || item.getVisibility() != View.VISIBLE) {
                continue;
            }
            ImageView icon = activity.findViewById(ICON_IDS[index]);
            TextView label = activity.findViewById(LABEL_IDS[index]);
            int color = index == activeIndex ? activeColor : mutedColor;
            icon.setColorFilter(color);
            label.setTextColor(color);
        }
    }
}
