package com.example.motogo.model;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * A rental booking with per-user motorcycle tracking backed by Supabase public.bookings.
 */
public class Booking {

    public static final String STATUS_PENDING = "Pending";
    public static final String STATUS_CONFIRMED = "Confirmed";
    public static final String STATUS_COMPLETED = "Completed";
    public static final String STATUS_CANCELLED = "Cancelled";

    /** Where the motorcycle is now: at the shop or with the rider. */
    public static final String TRACK_WITH_RIDER = "With rider";
    public static final String TRACK_AT_SHOP = "At shop";

    /** One GPS checkpoint on the local map. */
    public static final class LocationPoint {
        public final String area;
        public final double latitude;
        public final double longitude;
        public final float mapX;
        public final float mapY;

        public LocationPoint(String area, double latitude, double longitude,
                             float mapX, float mapY) {
            this.area = area;
            this.latitude = latitude;
            this.longitude = longitude;
            this.mapX = mapX;
            this.mapY = mapY;
        }
    }

    private final int id;
    private int motorcycleId;
    private final String motorcycleName;
    private final String shopName;
    private final String pickupDate;
    private final String returnDate;
    private final int days;
    private final int rentalFee;
    private final int deposit;
    private final int total;
    private String status;
    private String riderUserId = "";
    private String riderName = "";
    private String riderId = "USR-0001";
    private boolean withRider;
    private LocationPoint shopHub;
    private final List<LocationPoint> routePoints = new ArrayList<>();
    private int routeIndex;
    private LocationPoint persistedLocation;
    private String lastUpdated = "Just now";
    private String releasedAt = "";
    private String returnedAt = "";

    public Booking(int id, String motorcycleName, String shopName, String pickupDate,
                   String returnDate, int days, int rentalFee, int deposit, int total,
                   String status) {
        this.id = id;
        this.motorcycleName = motorcycleName;
        this.shopName = shopName;
        this.pickupDate = pickupDate;
        this.returnDate = returnDate;
        this.days = days;
        this.rentalFee = rentalFee;
        this.deposit = deposit;
        this.total = total;
        this.status = status;
        this.shopHub = new LocationPoint(shopName + " Hub", 13.6218, 123.1948, 0.24f, 0.54f);
    }

    public int getId() {
        return id;
    }

    public int getMotorcycleId() {
        return motorcycleId;
    }

    public void setMotorcycleId(int motorcycleId) {
        this.motorcycleId = motorcycleId;
    }

    /** Unique tracker code for this booking, e.g. "TRK-12". */
    public String getTrackerCode() {
        return "TRK-" + id;
    }

    public String getMotorcycleName() {
        return motorcycleName;
    }

    public String getShopName() {
        return shopName;
    }

    public String getPickupDate() {
        return pickupDate;
    }

    public String getReturnDate() {
        return returnDate;
    }

    public int getDays() {
        return days;
    }

    public int getRentalFee() {
        return rentalFee;
    }

    public int getDeposit() {
        return deposit;
    }

    public int getTotal() {
        return total;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRiderUserId() {
        return riderUserId;
    }

    public void setRiderUserId(String riderUserId) {
        this.riderUserId = riderUserId == null ? "" : riderUserId;
    }

    /** Name of the customer who booked the motorcycle. */
    public String getRiderName() {
        return riderName;
    }

    public void setRiderName(String riderName) {
        this.riderName = riderName;
    }

    /** Unique ID identifying the user/rider for tracking. */
    public String getRiderId() {
        return riderId;
    }

    public void setRiderId(String riderId) {
        this.riderId = riderId;
    }

    /** True while the rider has the motorcycle. */
    public boolean isWithRider() {
        return withRider;
    }

    public void setWithRider(boolean withRider) {
        this.withRider = withRider;
        this.lastUpdated = "Just now";
    }

    /** Hands the motorcycle to the rider and starts active per-user tracking. */
    public void releaseToRider(String timestamp) {
        this.withRider = true;
        this.releasedAt = timestamp;
        this.lastUpdated = timestamp;
        if (!routePoints.isEmpty()) {
            this.persistedLocation = routePoints.get(routeIndex);
        }
    }

    /** Marks the motorcycle back at the shop; optionally completes the booking. */
    public void returnToShop(boolean completeBooking, String timestamp) {
        this.withRider = false;
        this.persistedLocation = shopHub;
        this.lastUpdated = timestamp;
        if (completeBooking) {
            this.status = STATUS_COMPLETED;
            this.returnedAt = timestamp;
        }
    }

    /** Where the motorcycle is now. */
    public String getTrackerState() {
        return withRider ? TRACK_WITH_RIDER : TRACK_AT_SHOP;
    }

    public LocationPoint getShopHub() {
        return shopHub;
    }

    public void setShopHub(LocationPoint shopHub) {
        this.shopHub = shopHub;
    }

    public void setRoutePoints(List<LocationPoint> points) {
        this.routePoints.clear();
        if (points != null) {
            this.routePoints.addAll(points);
        }
        this.routeIndex = 0;
    }

    public List<LocationPoint> getRoutePoints() {
        return Collections.unmodifiableList(routePoints);
    }

    public void setPersistedLocation(LocationPoint location) {
        this.persistedLocation = location;
        if (location != null) {
            for (int i = 0; i < routePoints.size(); i++) {
                if (routePoints.get(i).area.equals(location.area)) {
                    this.routeIndex = i;
                    break;
                }
            }
        }
    }

    /** Current GPS point: the rider's unique live location when out, or the shop hub when parked. */
    public LocationPoint getCurrentLocation() {
        if (withRider) {
            if (persistedLocation != null && !persistedLocation.area.isEmpty()) {
                return persistedLocation;
            }
            if (!routePoints.isEmpty()) {
                return routePoints.get(routeIndex);
            }
        }
        return shopHub;
    }

    public String getCurrentLocationLabel() {
        return getCurrentLocation().area;
    }

    /** Example: "13.6240° N, 123.1945° E". */
    public String getCoordinatesText() {
        LocationPoint loc = getCurrentLocation();
        return String.format(Locale.US, "%.4f\u00B0 N, %.4f\u00B0 E", loc.latitude, loc.longitude);
    }

    /** Approximate distance in km between the shop hub and the rider's current point. */
    public double getDistanceFromShopKm() {
        if (!withRider) {
            return 0.0;
        }
        LocationPoint loc = getCurrentLocation();
        double dLat = (loc.latitude - shopHub.latitude) * 111.0;
        double dLng = (loc.longitude - shopHub.longitude) * 108.0;
        return Math.sqrt(dLat * dLat + dLng * dLng);
    }

    public String getDistanceLabel() {
        if (!withRider) {
            return "0.0 km (At shop)";
        }
        return String.format(Locale.US, "%.1f km from shop", getDistanceFromShopKm());
    }

    /** Path from the shop hub up to the rider's current checkpoint. */
    public List<LocationPoint> getTrailPoints() {
        List<LocationPoint> trail = new ArrayList<>();
        trail.add(shopHub);
        if (withRider) {
            if (!routePoints.isEmpty()) {
                for (int i = 0; i <= routeIndex && i < routePoints.size(); i++) {
                    trail.add(routePoints.get(i));
                }
            }
            LocationPoint current = getCurrentLocation();
            if (trail.isEmpty() || !trail.get(trail.size() - 1).area.equals(current.area)) {
                trail.add(current);
            }
        }
        return trail;
    }

    /** Moves this rider to their next GPS checkpoint along their unique route. */
    public void advanceSimulatedLocation(String timestamp) {
        if (withRider && routePoints.size() > 1) {
            routeIndex = (routeIndex + 1) % routePoints.size();
            persistedLocation = routePoints.get(routeIndex);
        }
        this.lastUpdated = timestamp;
    }

    public String getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(String lastUpdated) {
        this.lastUpdated = lastUpdated;
    }

    public String getReleasedAt() {
        return releasedAt;
    }

    public void setReleasedAt(String releasedAt) {
        this.releasedAt = releasedAt;
    }

    public String getReturnedAt() {
        return returnedAt;
    }

    public void setReturnedAt(String returnedAt) {
        this.returnedAt = returnedAt;
    }

    /** Example: "Dec 20, 2026 → Dec 22, 2026". */
    public String getDateRange() {
        return pickupDate + " \u2192 " + returnDate;
    }

    /** Builds a Booking from a Supabase public.bookings JSON row. */
    public static Booking fromJson(JSONObject json) {
        Booking booking = new Booking(
                json.optInt("id", 0),
                json.optString("motorcycle_name", ""),
                json.optString("shop_name", ""),
                json.optString("pickup_date", ""),
                json.optString("return_date", ""),
                json.optInt("days", 1),
                json.optInt("rental_fee", 0),
                json.optInt("deposit", 0),
                json.optInt("total", 0),
                json.optString("status", STATUS_PENDING)
        );
        booking.setMotorcycleId(json.optInt("motorcycle_id", 0));
        booking.setRiderUserId(json.optString("rider_user_id", ""));
        booking.setRiderName(json.optString("rider_name", ""));
        booking.setRiderId(json.optString("rider_code", "USR-0001"));
        booking.withRider = json.optBoolean("with_rider", false);

        String shopArea = json.optString("shop_area", "");
        if (shopArea.isEmpty()) {
            shopArea = booking.shopName + " Hub";
        }
        booking.setShopHub(new LocationPoint(
                shopArea,
                json.optDouble("shop_lat", 13.6218),
                json.optDouble("shop_lng", 123.1948),
                (float) json.optDouble("shop_map_x", 0.22),
                (float) json.optDouble("shop_map_y", 0.52)
        ));

        String currentArea = json.optString("current_area", "");
        if (!currentArea.isEmpty()) {
            booking.persistedLocation = new LocationPoint(
                    currentArea,
                    json.optDouble("current_lat", booking.shopHub.latitude),
                    json.optDouble("current_lng", booking.shopHub.longitude),
                    (float) json.optDouble("map_x", booking.shopHub.mapX),
                    (float) json.optDouble("map_y", booking.shopHub.mapY)
            );
        }

        booking.lastUpdated = json.optString("last_updated", "Just now");
        booking.releasedAt = json.optString("released_at", "");
        booking.returnedAt = json.optString("returned_at", "");
        return booking;
    }

    /** Serializes booking fields for Supabase INSERT. */
    public JSONObject toInsertJson() throws JSONException {
        LocationPoint loc = getCurrentLocation();
        JSONObject json = new JSONObject();
        if (motorcycleId > 0) {
            json.put("motorcycle_id", motorcycleId);
        }
        json.put("motorcycle_name", motorcycleName);
        json.put("shop_name", shopName);
        if (!riderUserId.isEmpty()) {
            json.put("rider_user_id", riderUserId);
        }
        json.put("rider_name", riderName);
        json.put("rider_code", riderId);
        json.put("pickup_date", pickupDate);
        json.put("return_date", returnDate);
        json.put("days", days);
        json.put("rental_fee", rentalFee);
        json.put("deposit", deposit);
        json.put("total", total);
        json.put("status", status);
        json.put("with_rider", withRider);
        json.put("current_area", loc.area);
        json.put("current_lat", loc.latitude);
        json.put("current_lng", loc.longitude);
        json.put("map_x", loc.mapX);
        json.put("map_y", loc.mapY);
        json.put("shop_area", shopHub.area);
        json.put("shop_lat", shopHub.latitude);
        json.put("shop_lng", shopHub.longitude);
        json.put("shop_map_x", shopHub.mapX);
        json.put("shop_map_y", shopHub.mapY);
        json.put("last_updated", lastUpdated);
        json.put("released_at", releasedAt);
        json.put("returned_at", returnedAt);
        return json;
    }

    /** Serializes mutable status, custody, and GPS tracking fields for Supabase PATCH. */
    public JSONObject toTrackingUpdateJson() throws JSONException {
        LocationPoint loc = getCurrentLocation();
        JSONObject json = new JSONObject();
        json.put("status", status);
        json.put("with_rider", withRider);
        json.put("current_area", loc.area);
        json.put("current_lat", loc.latitude);
        json.put("current_lng", loc.longitude);
        json.put("map_x", loc.mapX);
        json.put("map_y", loc.mapY);
        json.put("last_updated", lastUpdated);
        json.put("released_at", releasedAt);
        json.put("returned_at", returnedAt);
        return json;
    }
}
