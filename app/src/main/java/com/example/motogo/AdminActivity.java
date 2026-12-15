package com.example.motogo;

import androidx.fragment.app.Fragment;

import com.example.motogo.fragment.AdminDashboardFragment;
import com.example.motogo.fragment.AdminListFragment;
import com.example.motogo.fragment.ProfileFragment;
import com.example.motogo.ui.BottomNav;

/**
 * Admin host shell with one stationary global bottom navigation bar.
 * Tabs: Dashboard, Users, Bookings, Profile.
 */
public class AdminActivity extends BaseNavHostActivity {

    @Override
    protected BottomNav.Tab[] createNavTabs() {
        return new BottomNav.Tab[]{
                new BottomNav.Tab(R.drawable.ic_check, getString(R.string.nav_dashboard),
                        () -> selectTab(BottomNav.ADMIN_DASHBOARD)),
                new BottomNav.Tab(R.drawable.ic_users, getString(R.string.nav_users),
                        () -> selectTab(BottomNav.ADMIN_USERS)),
                new BottomNav.Tab(R.drawable.ic_calendar, getString(R.string.nav_bookings),
                        () -> selectTab(BottomNav.ADMIN_BOOKINGS)),
                new BottomNav.Tab(R.drawable.ic_profile, getString(R.string.nav_profile),
                        () -> selectTab(BottomNav.ADMIN_PROFILE))
        };
    }

    @Override
    protected Fragment createTabRootFragment(int tabIndex) {
        if (tabIndex == BottomNav.ADMIN_USERS) {
            return AdminListFragment.newInstance(AdminListFragment.USERS);
        } else if (tabIndex == BottomNav.ADMIN_BOOKINGS) {
            return AdminListFragment.newInstance(AdminListFragment.BOOKINGS);
        } else if (tabIndex == BottomNav.ADMIN_PROFILE) {
            return ProfileFragment.newInstance(BottomNav.ADMIN_PROFILE);
        }
        return new AdminDashboardFragment();
    }

    public void openAdminList(String type) {
        if (AdminListFragment.USERS.equals(type)) {
            selectTab(BottomNav.ADMIN_USERS);
        } else if (AdminListFragment.BOOKINGS.equals(type)) {
            selectTab(BottomNav.ADMIN_BOOKINGS);
        } else {
            openScreen(AdminListFragment.newInstance(type));
        }
    }
}
