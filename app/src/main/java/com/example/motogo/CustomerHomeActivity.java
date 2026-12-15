package com.example.motogo;

import androidx.fragment.app.Fragment;

import com.example.motogo.fragment.BookingFragment;
import com.example.motogo.fragment.ConfirmationFragment;
import com.example.motogo.fragment.CustomerHomeFragment;
import com.example.motogo.fragment.MotorTrackerFragment;
import com.example.motogo.fragment.MotorcycleDetailsFragment;
import com.example.motogo.fragment.MyBookingsFragment;
import com.example.motogo.fragment.ProfileFragment;
import com.example.motogo.ui.BottomNav;

/**
 * Customer host shell with one stationary global bottom navigation bar.
 * Tabs: Home, Bookings, Profile.
 */
public class CustomerHomeActivity extends BaseNavHostActivity {

    @Override
    protected BottomNav.Tab[] createNavTabs() {
        return new BottomNav.Tab[]{
                new BottomNav.Tab(R.drawable.ic_bike, getString(R.string.nav_home),
                        () -> selectTab(BottomNav.CUSTOMER_HOME)),
                new BottomNav.Tab(R.drawable.ic_calendar, getString(R.string.nav_bookings),
                        () -> selectTab(BottomNav.CUSTOMER_BOOKINGS)),
                new BottomNav.Tab(R.drawable.ic_profile, getString(R.string.nav_profile),
                        () -> selectTab(BottomNav.CUSTOMER_PROFILE))
        };
    }

    @Override
    protected Fragment createTabRootFragment(int tabIndex) {
        if (tabIndex == BottomNav.CUSTOMER_BOOKINGS) {
            return new MyBookingsFragment();
        } else if (tabIndex == BottomNav.CUSTOMER_PROFILE) {
            return ProfileFragment.newInstance(BottomNav.CUSTOMER_PROFILE);
        }
        return new CustomerHomeFragment();
    }

    public void openMotorcycleDetails(int motorcycleId) {
        openScreen(MotorcycleDetailsFragment.newInstance(motorcycleId));
    }

    public void openBookingForm(int motorcycleId) {
        openScreen(BookingFragment.newInstance(motorcycleId));
    }

    public void openConfirmation(int bookingId) {
        openScreen(ConfirmationFragment.newInstance(bookingId));
    }

    public void openMotorTracker(int bookingId) {
        openScreen(MotorTrackerFragment.newInstance(bookingId, false));
    }
}
