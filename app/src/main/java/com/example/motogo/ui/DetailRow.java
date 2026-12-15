package com.example.motogo.ui;

/** One row of a detail list: icon, title, a small line of text, a value or a status badge. */
public final class DetailRow {

    private final String title;
    private String meta = "";
    private String value = "";
    private String badge = null;
    private int iconRes = com.example.motogo.R.drawable.ic_bike;
    private int iconTint = com.example.motogo.R.color.moto_green;
    private int iconBackground = com.example.motogo.R.drawable.bg_circle_light;

    public DetailRow(String title) {
        this.title = title;
    }

    public DetailRow meta(String text) {
        this.meta = text;
        return this;
    }

    public DetailRow value(String text) {
        this.value = text;
        return this;
    }

    public DetailRow badge(String status) {
        this.badge = status;
        return this;
    }

    public DetailRow icon(int drawableRes, int tintColorRes, int backgroundRes) {
        this.iconRes = drawableRes;
        this.iconTint = tintColorRes;
        this.iconBackground = backgroundRes;
        return this;
    }

    public String getTitle() {
        return title;
    }

    public String getMeta() {
        return meta;
    }

    public String getValue() {
        return value;
    }

    public String getBadge() {
        return badge;
    }

    public int getIconRes() {
        return iconRes;
    }

    public int getIconTint() {
        return iconTint;
    }

    public int getIconBackground() {
        return iconBackground;
    }
}
