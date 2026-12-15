package com.example.motogo;

import androidx.fragment.app.Fragment;

import com.example.motogo.fragment.AddMotorcycleFragment;
import com.example.motogo.fragment.ManageBookingFragment;
import com.example.motogo.fragment.ManageMotorcyclesFragment;
import com.example.motogo.fragment.MotorTrackerFragment;
import com.example.motogo.fragment.ProfileFragment;
import com.example.motogo.fragment.ShopActionsFragment;
import com.example.motogo.fragment.ShopBookingsFragment;
import com.example.motogo.fragment.ShopDashboardFragment;
import com.example.motogo.fragment.ShopRequestsFragment;
import com.example.motogo.fragment.ShopTrackerFragment;
import com.example.motogo.ui.BottomNav;

/**
 * Shop owner host shell with one stationary global bottom navigation bar.
 * Tabs: Dashboard, Bookings, Requests, Tracker, Profile.
 */
public class ShopOwnerActivity extends BaseNavHostActivity {

    @Override
    protected BottomNav.Tab[] createNavTabs() {
        return new BottomNav.Tab[]{
                new BottomNav.Tab(R.drawable.ic_shop, getString(R.string.nav_dashboard),
                        () -> selectTab(BottomNav.SHOP_DASHBOARD)),
                new BottomNav.Tab(R.drawable.ic_calendar, getString(R.string.nav_bookings),
                        () -> selectTab(BottomNav.SHOP_BOOKINGS)),
                new BottomNav.Tab(R.drawable.ic_check, getString(R.string.nav_requests),
                        () -> selectTab(BottomNav.SHOP_REQUESTS)),
                new BottomNav.Tab(R.drawable.ic_pin_small, getString(R.string.nav_tracker),
                        () -> selectTab(BottomNav.SHOP_TRACKER)),
                new BottomNav.Tab(R.drawable.ic_profile, getString(R.string.nav_profile),
                        () -> selectTab(BottomNav.SHOP_PROFILE))
        };
    }

    @Override
    protected Fragment createTabRootFragment(int tabIndex) {
        if (tabIndex == BottomNav.SHOP_BOOKINGS) {
            return new ShopBookingsFragment();
        } else if (tabIndex == BottomNav.SHOP_REQUESTS) {
            return new ShopRequestsFragment();
        } else if (tabIndex == BottomNav.SHOP_TRACKER) {
            return new ShopTrackerFragment();
        } else if (tabIndex == BottomNav.SHOP_PROFILE) {
            return ProfileFragment.newInstance(BottomNav.SHOP_PROFILE);
        }
        return new ShopDashboardFragment();
    }

    public void openShopActions() {
        openScreen(new ShopActionsFragment());
    }

    public void openManageMotorcycles() {
        openScreen(new ManageMotorcyclesFragment());
    }

    public void openAddMotorcycle() {
        openScreen(new AddMotorcycleFragment());
    }

    public void openManageBooking(int bookingId) {
        openScreen(ManageBookingFragment.newInstance(bookingId));
    }

    public void openMotorTracker(int bookingId) {
        openScreen(MotorTrackerFragment.newInstance(bookingId, true));
    }
}
