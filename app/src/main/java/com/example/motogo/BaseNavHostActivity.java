package com.example.motogo;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.ui.BottomNav;
import com.example.motogo.ui.NavTabAware;

/**
 * Shared single-shell host with one stationary global bottom navigation bar.
 * Switching tabs or opening detail screens swaps only the content fragment above the bar,
 * so the bottom navbar never animates or reloads.
 */
public abstract class BaseNavHostActivity extends BaseActivity {

    private int currentTab = 0;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nav_host);
        applyInsets(R.id.root);

        BottomNav.bind(this, currentTab, createNavTabs());

        getSupportFragmentManager().addOnBackStackChangedListener(this::syncActiveTabHighlight);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                navigateBack();
            }
        });

        if (savedInstanceState == null) {
            replaceContentInstant(createTabRootFragment(0));
        } else {
            syncActiveTabHighlight();
        }
    }

    /** Tabs shown in the stationary global bottom navigation bar for this role. */
    protected abstract BottomNav.Tab[] createNavTabs();

    /** Root content component for a bottom-nav tab index. */
    protected abstract Fragment createTabRootFragment(int tabIndex);

    /**
     * Switches to a bottom-nav tab cleanly: clears any detail back stack and swaps only the
     * content fragment with zero navbar animation.
     */
    public void selectTab(int tabIndex) {
        FragmentManager fm = getSupportFragmentManager();
        if (tabIndex == currentTab && fm.getBackStackEntryCount() == 0) {
            return;
        }
        if (fm.getBackStackEntryCount() > 0) {
            fm.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        }
        currentTab = tabIndex;
        replaceContentInstant(createTabRootFragment(tabIndex));
        BottomNav.setActive(this, tabIndex);
    }

    /**
     * Opens a child/detail screen inside the content container while keeping the global
     * bottom navigation bar fixed in place.
     */
    public void openScreen(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .setCustomAnimations(
                        android.R.anim.fade_in,
                        android.R.anim.fade_out,
                        android.R.anim.fade_in,
                        android.R.anim.fade_out)
                .replace(R.id.contentContainer, fragment)
                .addToBackStack(null)
                .commit();

        if (fragment instanceof NavTabAware) {
            BottomNav.setActive(this, ((NavTabAware) fragment).getNavTabIndex());
        }
    }

    /** Pops a detail screen, or returns to tab 0, or exits to Login. */
    public void navigateBack() {
        FragmentManager fm = getSupportFragmentManager();
        if (fm.getBackStackEntryCount() > 0) {
            fm.popBackStack();
            return;
        }
        if (currentTab != 0) {
            selectTab(0);
            return;
        }
        finish();
    }

    /** Signs out of Supabase, clears local session caches, and returns to Login. */
    public void logout() {
        MotoGoRepository.signOut(() -> {
            Toast.makeText(this, "You have logged out.", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }

    private void replaceContentInstant(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.contentContainer, fragment)
                .commit();
    }

    private void syncActiveTabHighlight() {
        Fragment visible = getSupportFragmentManager().findFragmentById(R.id.contentContainer);
        if (visible instanceof NavTabAware) {
            int tab = ((NavTabAware) visible).getNavTabIndex();
            BottomNav.setActive(this, tab);
        } else {
            BottomNav.setActive(this, currentTab);
        }
    }
}
