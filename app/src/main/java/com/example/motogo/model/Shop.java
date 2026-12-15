package com.example.motogo.model;

import org.json.JSONObject;

/**
 * A rental shop stored in Supabase public.shops.
 */
public class Shop {

    public final int id;
    public final String ownerId;
    public final String name;
    public final String city;
    public final String hubArea;
    public final double latitude;
    public final double longitude;
    public final float mapX;
    public final float mapY;

    public Shop(int id, String ownerId, String name, String city, String hubArea,
                double latitude, double longitude, float mapX, float mapY) {
        this.id = id;
        this.ownerId = ownerId;
        this.name = name;
        this.city = city;
        this.hubArea = hubArea;
        this.latitude = latitude;
        this.longitude = longitude;
        this.mapX = mapX;
        this.mapY = mapY;
    }

    public static Shop fromJson(JSONObject json) {
        String name = json.optString("name", "");
        String hubArea = json.optString("hub_area", "");
        if (hubArea.isEmpty()) {
            hubArea = name + " Hub";
        }
        return new Shop(
                json.optInt("id", 0),
                json.optString("owner_id", ""),
                name,
                json.optString("city", "Naga City"),
                hubArea,
                json.optDouble("latitude", 13.6218),
                json.optDouble("longitude", 123.1948),
                (float) json.optDouble("map_x", 0.22),
                (float) json.optDouble("map_y", 0.52)
        );
    }
}
