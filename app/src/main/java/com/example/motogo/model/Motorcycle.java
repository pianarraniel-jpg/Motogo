package com.example.motogo.model;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

/**
 * A motorcycle offered for rent, stored in Supabase public.motorcycles.
 */
public class Motorcycle {

    private final int id;
    private final String name;
    private final String type;
    private final String engineCc;
    private final String transmission;
    private final String fuelType;
    private final String location;
    private final String shopName;
    private final String description;
    private final int pricePerDay;
    private final int securityDeposit;
    private final double rating;

    public Motorcycle(int id, String name, String type, String engineCc, String transmission,
                      String fuelType, String location, String shopName, String description,
                      int pricePerDay, int securityDeposit, double rating) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.engineCc = engineCc;
        this.transmission = transmission;
        this.fuelType = fuelType;
        this.location = location;
        this.shopName = shopName;
        this.description = description;
        this.pricePerDay = pricePerDay;
        this.securityDeposit = securityDeposit;
        this.rating = rating;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public String getEngineCc() {
        return engineCc;
    }

    public String getTransmission() {
        return transmission;
    }

    public String getFuelType() {
        return fuelType;
    }

    public String getLocation() {
        return location;
    }

    public String getShopName() {
        return shopName;
    }

    public String getDescription() {
        return description;
    }

    public int getPricePerDay() {
        return pricePerDay;
    }

    public int getSecurityDeposit() {
        return securityDeposit;
    }

    public double getRating() {
        return rating;
    }

    /** Example: "4.8". */
    public String getRatingText() {
        return String.format(Locale.US, "%.1f", rating);
    }

    /** Example: "125cc • Automatic". */
    public String getEngineAndTransmission() {
        return engineCc + " \u2022 " + transmission;
    }

    public static Motorcycle fromJson(JSONObject json) {
        return new Motorcycle(
                json.optInt("id", 0),
                json.optString("name", ""),
                json.optString("type", "Scooter"),
                json.optString("engine_cc", "125cc"),
                json.optString("transmission", "Automatic"),
                json.optString("fuel_type", "Gasoline"),
                json.optString("location", "Naga City"),
                json.optString("shop_name", ""),
                json.optString("description", ""),
                json.optInt("price_per_day", 0),
                json.optInt("security_deposit", 1000),
                json.optDouble("rating", 4.8)
        );
    }

    public JSONObject toInsertJson() throws JSONException {
        JSONObject json = new JSONObject();
        json.put("name", name);
        json.put("type", type);
        json.put("engine_cc", engineCc);
        json.put("transmission", transmission);
        json.put("fuel_type", fuelType);
        json.put("location", location);
        json.put("shop_name", shopName);
        json.put("description", description);
        json.put("price_per_day", pricePerDay);
        json.put("security_deposit", securityDeposit);
        json.put("rating", rating);
        return json;
    }
}
