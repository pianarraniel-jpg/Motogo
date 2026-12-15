package com.example.motogo.ui;

/**
 * Implemented by hosted content fragments to report which global bottom-nav tab
 * should be highlighted while the fragment is visible.
 */
public interface NavTabAware {
    int getNavTabIndex();
}
