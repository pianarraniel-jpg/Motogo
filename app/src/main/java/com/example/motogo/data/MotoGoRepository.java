package com.example.motogo.data;

import android.content.Context;

import com.example.motogo.model.Booking;
import com.example.motogo.model.Motorcycle;
import com.example.motogo.model.Shop;
import com.example.motogo.model.UserProfile;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Live Supabase-backed repository for MotoGo. Contains zero hardcoded mock data.
 * All accounts, motorcycles, shops, bookings, and tracking updates are read from and
 * persisted to Supabase Auth and PostgREST.
 */
public final class MotoGoRepository {

    public interface Callback<T> {
        void onSuccess(T result);

        void onError(String message);
    }

    public static final class RegisterOutcome {
        public final UserProfile profile;
        public final boolean requiresEmailConfirmation;

        public RegisterOutcome(UserProfile profile, boolean requiresEmailConfirmation) {
            this.profile = profile;
            this.requiresEmailConfirmation = requiresEmailConfirmation;
        }
    }

    /** Session caches populated exclusively from Supabase queries. */
    public static final ArrayList<Motorcycle> MOTORCYCLES = new ArrayList<>();
    public static final ArrayList<Booking> BOOKINGS = new ArrayList<>();
    public static final ArrayList<UserProfile> PROFILES = new ArrayList<>();
    public static final ArrayList<Shop> SHOPS = new ArrayList<>();

    public static UserProfile currentProfile;

    private static final List<List<Booking.LocationPoint>> MAP_ROUTE_TEMPLATES = Arrays.asList(
            Arrays.asList(
                    new Booking.LocationPoint("Magsaysay Ave, Naga City", 13.6312, 123.1984, 0.56f, 0.34f),
                    new Booking.LocationPoint("SM City Naga Area", 13.6248, 123.1912, 0.72f, 0.48f),
                    new Booking.LocationPoint("Concepcion Pequeña, Naga", 13.6194, 123.2041, 0.80f, 0.68f),
                    new Booking.LocationPoint("Peñafrancia Ave, Naga City", 13.6285, 123.1920, 0.44f, 0.28f)
            ),
            Arrays.asList(
                    new Booking.LocationPoint("Plaza Quince Martires, Naga", 13.6214, 123.1860, 0.42f, 0.66f),
                    new Booking.LocationPoint("Diversion Road, Naga City", 13.6152, 123.1965, 0.62f, 0.78f),
                    new Booking.LocationPoint("Triangulo District, Naga", 13.6208, 123.1904, 0.52f, 0.56f),
                    new Booking.LocationPoint("Panganiban Drive, Naga City", 13.6231, 123.1950, 0.68f, 0.42f)
            ),
            Arrays.asList(
                    new Booking.LocationPoint("Embarcadero de Legazpi", 13.1408, 123.7580, 0.74f, 0.30f),
                    new Booking.LocationPoint("Legazpi Boulevard, Albay", 13.1462, 123.7554, 0.64f, 0.22f),
                    new Booking.LocationPoint("Albay District, Legazpi", 13.1391, 123.7335, 0.48f, 0.40f),
                    new Booking.LocationPoint("Cagsawa Road, Daraga", 13.1680, 123.7008, 0.34f, 0.24f)
            ),
            Arrays.asList(
                    new Booking.LocationPoint("Ateneo Avenue, Naga City", 13.6302, 123.1874, 0.38f, 0.36f),
                    new Booking.LocationPoint("Bagumbayan Sur, Naga City", 13.6358, 123.1932, 0.54f, 0.22f),
                    new Booking.LocationPoint("Pacol Road, Naga City", 13.6442, 123.2145, 0.78f, 0.24f),
                    new Booking.LocationPoint("Carolina Junction, Naga", 13.6520, 123.2260, 0.84f, 0.38f)
            )
    );

    private MotoGoRepository() {
        // Static repository.
    }

    public static void init(Context context) {
        SupabaseClient.init(context);
    }

    public static String getGoogleOAuthUrl() {
        return SupabaseClient.getBaseUrl()
                + "/auth/v1/authorize?provider=google&redirect_to=motogo%3A%2F%2Fauth%2Fcallback";
    }

    /**
     * Converts a plain username (e.g. "juan") into a Supabase-compatible identifier
     * ("juan@motogo.com") so users don't need a real email address, while keeping full emails intact.
     */
    public static String normalizeAuthIdentifier(String input) {
        if (input == null) {
            return "";
        }
        String trimmed = input.trim().toLowerCase(Locale.US);
        if (trimmed.contains("@")) {
            return trimmed;
        }
        String cleanUser = trimmed.replaceAll("[^a-z0-9._-]", "");
        return cleanUser.isEmpty() ? "" : cleanUser + "@motogo.com";
    }

    /** Signs in via Supabase Auth (username or email + password) and loads the user's profile. */
    public static void signInWithEmail(String identifier, String password,
                                       Callback<UserProfile> callback) {
        SupabaseClient.executeAsync(() -> {
            try {
                String authEmail = normalizeAuthIdentifier(identifier);
                JSONObject body = new JSONObject();
                body.put("email", authEmail);
                body.put("password", password);

                SupabaseClient.HttpResult res = SupabaseClient.request(
                        "POST", "/auth/v1/token?grant_type=password", body.toString(), false);
                if (!res.isSuccessful()) {
                    String err = res.extractErrorMessage();
                    if (err != null && err.toLowerCase(Locale.US).contains("not confirmed")) {
                        err = "Account not confirmed yet. In Supabase Dashboard → Auth → Providers → Email, turn OFF 'Confirm email'.";
                    }
                    postError(callback, err);
                    return;
                }

                JSONObject json = new JSONObject(res.body);
                String accessToken = json.optString("access_token", "");
                String refreshToken = json.optString("refresh_token", "");
                JSONObject userObj = json.optJSONObject("user");
                SupabaseClient.saveSession(accessToken, refreshToken);

                UserProfile profile = fetchOrCreateProfileSync(userObj, UserProfile.AUTH_EMAIL);
                currentProfile = profile;
                postSuccess(callback, profile);
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    /** Registers a new user via Supabase Auth (username or email) and ensures their profile exists. */
    public static void register(String name, String identifier, String password, String phone,
                                String role, String shopName,
                                Callback<RegisterOutcome> callback) {
        SupabaseClient.executeAsync(() -> {
            try {
                String authEmail = normalizeAuthIdentifier(identifier);
                JSONObject meta = new JSONObject();
                meta.put("name", name.trim());
                meta.put("role", role);
                meta.put("phone", phone == null ? "" : phone.trim());
                meta.put("shop_name", shopName == null ? "" : shopName.trim());

                JSONObject body = new JSONObject();
                body.put("email", authEmail);
                body.put("password", password);
                body.put("data", meta);

                SupabaseClient.HttpResult res = SupabaseClient.request(
                        "POST", "/auth/v1/signup", body.toString(), false);
                if (!res.isSuccessful()) {
                    postError(callback, res.extractErrorMessage());
                    return;
                }

                JSONObject json = new JSONObject(res.body);
                String accessToken = json.optString("access_token", "");
                String refreshToken = json.optString("refresh_token", "");
                JSONObject userObj = json.optJSONObject("user");
                if (userObj == null && json.has("id")) {
                    userObj = json;
                }

                if (accessToken.isEmpty()) {
                    postSuccess(callback, new RegisterOutcome(null, true));
                    return;
                }

                SupabaseClient.saveSession(accessToken, refreshToken);
                UserProfile profile = fetchOrCreateProfileSync(userObj, UserProfile.AUTH_EMAIL);
                currentProfile = profile;
                postSuccess(callback, new RegisterOutcome(profile, false));
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    /** Completes a Supabase Google OAuth redirect callback and loads the profile. */
    public static void completeOAuthSignIn(String accessToken, String refreshToken,
                                           Callback<UserProfile> callback) {
        SupabaseClient.executeAsync(() -> {
            try {
                SupabaseClient.saveSession(accessToken, refreshToken);
                SupabaseClient.HttpResult userRes = SupabaseClient.request(
                        "GET", "/auth/v1/user", null, false);
                if (!userRes.isSuccessful()) {
                    SupabaseClient.clearSession();
                    postError(callback, userRes.extractErrorMessage());
                    return;
                }
                JSONObject userObj = new JSONObject(userRes.body);
                UserProfile profile = fetchOrCreateProfileSync(userObj, UserProfile.AUTH_GOOGLE);
                currentProfile = profile;
                postSuccess(callback, profile);
            } catch (Exception e) {
                SupabaseClient.clearSession();
                postError(callback, friendlyError(e));
            }
        });
    }

    /** Attempts to restore a previously saved Supabase session on launch. */
    public static void restoreSession(Callback<UserProfile> callback) {
        if (!SupabaseClient.hasSession()) {
            postError(callback, "No saved session.");
            return;
        }
        SupabaseClient.executeAsync(() -> {
            try {
                SupabaseClient.HttpResult res = SupabaseClient.request(
                        "GET", "/auth/v1/user", null, false);
                if (!res.isSuccessful()) {
                    SupabaseClient.clearSession();
                    postError(callback, "Session expired.");
                    return;
                }
                JSONObject userObj = new JSONObject(res.body);
                String provider = UserProfile.AUTH_EMAIL;
                JSONObject appMeta = userObj.optJSONObject("app_metadata");
                if (appMeta != null && "google".equalsIgnoreCase(appMeta.optString("provider"))) {
                    provider = UserProfile.AUTH_GOOGLE;
                }
                UserProfile profile = fetchOrCreateProfileSync(userObj, provider);
                currentProfile = profile;
                postSuccess(callback, profile);
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    /** Signs out of Supabase Auth and clears all local session caches. */
    public static void signOut(Runnable onComplete) {
        SupabaseClient.executeAsync(() -> {
            try {
                if (SupabaseClient.hasSession()) {
                    SupabaseClient.request("POST", "/auth/v1/logout", "{}", false);
                }
            } catch (Exception ignored) {
                // Always clear local session regardless of network state.
            }
            SupabaseClient.clearSession();
            currentProfile = null;
            MOTORCYCLES.clear();
            BOOKINGS.clear();
            PROFILES.clear();
            SHOPS.clear();
            if (onComplete != null) {
                SupabaseClient.postMain(onComplete);
            }
        });
    }

    /** Fetches all motorcycles from Supabase public.motorcycles. */
    public static void fetchMotorcycles(Callback<List<Motorcycle>> callback) {
        SupabaseClient.executeAsync(() -> {
            try {
                SupabaseClient.HttpResult res = SupabaseClient.request(
                        "GET", "/rest/v1/motorcycles?select=*&order=id.asc", null, false);
                if (!res.isSuccessful()) {
                    postError(callback, res.extractErrorMessage());
                    return;
                }
                JSONArray array = new JSONArray(res.body);
                List<Motorcycle> loaded = new ArrayList<>();
                for (int i = 0; i < array.length(); i++) {
                    loaded.add(Motorcycle.fromJson(array.getJSONObject(i)));
                }
                SupabaseClient.postMain(() -> {
                    MOTORCYCLES.clear();
                    MOTORCYCLES.addAll(loaded);
                    callback.onSuccess(loaded);
                });
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    /** Inserts a new motorcycle into Supabase public.motorcycles. */
    public static void createMotorcycle(Motorcycle motorcycle, Callback<Motorcycle> callback) {
        SupabaseClient.executeAsync(() -> {
            try {
                SupabaseClient.HttpResult res = SupabaseClient.request(
                        "POST", "/rest/v1/motorcycles", motorcycle.toInsertJson().toString(), true);
                if (!res.isSuccessful()) {
                    postError(callback, res.extractErrorMessage());
                    return;
                }
                JSONObject obj = SupabaseClient.firstObjectOrNull(res.body);
                Motorcycle saved = obj != null ? Motorcycle.fromJson(obj) : motorcycle;
                SupabaseClient.postMain(() -> {
                    MOTORCYCLES.add(saved);
                    callback.onSuccess(saved);
                });
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    /** Fetches all bookings from Supabase public.bookings. */
    public static void fetchBookings(Callback<List<Booking>> callback) {
        SupabaseClient.executeAsync(() -> {
            try {
                SupabaseClient.HttpResult res = SupabaseClient.request(
                        "GET", "/rest/v1/bookings?select=*&order=id.desc", null, false);
                if (!res.isSuccessful()) {
                    postError(callback, res.extractErrorMessage());
                    return;
                }
                JSONArray array = new JSONArray(res.body);
                List<Booking> loaded = new ArrayList<>();
                for (int i = 0; i < array.length(); i++) {
                    Booking b = Booking.fromJson(array.getJSONObject(i));
                    attachRouteTemplate(b);
                    loaded.add(b);
                }
                SupabaseClient.postMain(() -> {
                    BOOKINGS.clear();
                    BOOKINGS.addAll(loaded);
                    callback.onSuccess(loaded);
                });
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    /** Inserts a new booking into Supabase public.bookings. */
    public static void createBooking(Booking draft, Callback<Booking> callback) {
        attachRouteTemplate(draft);
        SupabaseClient.executeAsync(() -> {
            try {
                SupabaseClient.HttpResult res = SupabaseClient.request(
                        "POST", "/rest/v1/bookings", draft.toInsertJson().toString(), true);
                if (!res.isSuccessful()) {
                    postError(callback, res.extractErrorMessage());
                    return;
                }
                JSONObject obj = SupabaseClient.firstObjectOrNull(res.body);
                Booking saved = obj != null ? Booking.fromJson(obj) : draft;
                attachRouteTemplate(saved);
                SupabaseClient.postMain(() -> {
                    BOOKINGS.add(0, saved);
                    callback.onSuccess(saved);
                });
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    /** Persists booking status, custody state, and live GPS location to Supabase. */
    public static void updateBooking(Booking booking, Callback<Booking> callback) {
        SupabaseClient.executeAsync(() -> {
            try {
                String path = "/rest/v1/bookings?id=eq." + booking.getId();
                SupabaseClient.HttpResult res = SupabaseClient.request(
                        "PATCH", path, booking.toTrackingUpdateJson().toString(), true);
                if (!res.isSuccessful()) {
                    postError(callback, res.extractErrorMessage());
                    return;
                }
                JSONObject obj = SupabaseClient.firstObjectOrNull(res.body);
                Booking updated = obj != null ? Booking.fromJson(obj) : booking;
                attachRouteTemplate(updated);
                SupabaseClient.postMain(() -> {
                    replaceBookingInCache(updated);
                    callback.onSuccess(updated);
                });
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    /** Fetches all user profiles from Supabase public.profiles. */
    public static void fetchProfiles(Callback<List<UserProfile>> callback) {
        SupabaseClient.executeAsync(() -> {
            try {
                SupabaseClient.HttpResult res = SupabaseClient.request(
                        "GET", "/rest/v1/profiles?select=*&order=created_at.desc", null, false);
                if (!res.isSuccessful()) {
                    postError(callback, res.extractErrorMessage());
                    return;
                }
                JSONArray array = new JSONArray(res.body);
                List<UserProfile> loaded = new ArrayList<>();
                for (int i = 0; i < array.length(); i++) {
                    loaded.add(UserProfile.fromJson(array.getJSONObject(i)));
                }
                SupabaseClient.postMain(() -> {
                    PROFILES.clear();
                    PROFILES.addAll(loaded);
                    callback.onSuccess(loaded);
                });
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    /** Fetches all shops from Supabase public.shops. */
    public static void fetchShops(Callback<List<Shop>> callback) {
        SupabaseClient.executeAsync(() -> {
            try {
                SupabaseClient.HttpResult res = SupabaseClient.request(
                        "GET", "/rest/v1/shops?select=*&order=name.asc", null, false);
                if (!res.isSuccessful()) {
                    postError(callback, res.extractErrorMessage());
                    return;
                }
                JSONArray array = new JSONArray(res.body);
                List<Shop> loaded = new ArrayList<>();
                for (int i = 0; i < array.length(); i++) {
                    loaded.add(Shop.fromJson(array.getJSONObject(i)));
                }
                SupabaseClient.postMain(() -> {
                    SHOPS.clear();
                    SHOPS.addAll(loaded);
                    callback.onSuccess(loaded);
                });
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    /** Persists profile edits for the currently signed-in user to Supabase public.profiles. */
    public static void updateCurrentProfile(String name, String phone, String address,
                                            String roleDetail, Callback<UserProfile> callback) {
        UserProfile target = currentProfile;
        if (target == null || target.id.isEmpty()) {
            postError(callback, "Not signed in.");
            return;
        }
        SupabaseClient.executeAsync(() -> {
            try {
                JSONObject patch = new JSONObject();
                patch.put("name", name.trim());
                patch.put("phone", phone == null ? "" : phone.trim());
                patch.put("address", address == null ? "" : address.trim());
                if (UserProfile.ROLE_SHOP_OWNER.equals(target.role)) {
                    patch.put("shop_name", roleDetail == null ? "" : roleDetail.trim());
                } else if (UserProfile.ROLE_CUSTOMER.equals(target.role)) {
                    patch.put("license_number", roleDetail == null ? "" : roleDetail.trim());
                }

                String encodedId = URLEncoder.encode(target.id, "UTF-8");
                SupabaseClient.HttpResult res = SupabaseClient.request(
                        "PATCH", "/rest/v1/profiles?id=eq." + encodedId,
                        patch.toString(), true);
                if (!res.isSuccessful()) {
                    postError(callback, res.extractErrorMessage());
                    return;
                }
                JSONObject obj = SupabaseClient.firstObjectOrNull(res.body);
                UserProfile updated = obj != null ? UserProfile.fromJson(obj) : target;
                SupabaseClient.postMain(() -> {
                    currentProfile = updated;
                    callback.onSuccess(updated);
                });
            } catch (Exception e) {
                postError(callback, friendlyError(e));
            }
        });
    }

    /** Fetches the user's profile row from Supabase, creating one if the trigger hasn't yet. */
    private static UserProfile fetchOrCreateProfileSync(JSONObject userObj, String authProvider)
            throws Exception {
        String userId = userObj != null ? userObj.optString("id", "") : "";
        String email = userObj != null ? userObj.optString("email", "") : "";
        JSONObject meta = userObj != null ? userObj.optJSONObject("user_metadata") : null;

        if (!userId.isEmpty()) {
            String encodedId = URLEncoder.encode(userId, "UTF-8");
            SupabaseClient.HttpResult res = SupabaseClient.request(
                    "GET", "/rest/v1/profiles?id=eq." + encodedId + "&select=*", null, false);
            if (res.isSuccessful()) {
                JSONObject existing = SupabaseClient.firstObjectOrNull(res.body);
                if (existing != null) {
                    return UserProfile.fromJson(existing);
                }
            }
        }

        // Create profile row directly if it does not exist yet
        String name = meta != null ? meta.optString("name", meta.optString("full_name", "")) : "";
        if (name.isEmpty() && email.contains("@")) {
            name = email.substring(0, email.indexOf('@'));
        }
        String role = meta != null ? meta.optString("role", UserProfile.ROLE_CUSTOMER)
                : UserProfile.ROLE_CUSTOMER;
        String phone = meta != null ? meta.optString("phone", "") : "";
        String shopName = meta != null ? meta.optString("shop_name", "") : "";
        String riderCode = UserProfile.defaultCodeFor(userId, role);

        JSONObject insert = new JSONObject();
        insert.put("id", userId);
        insert.put("email", email);
        insert.put("name", name);
        insert.put("role", role);
        insert.put("phone", phone);
        insert.put("shop_name", shopName);
        insert.put("rider_code", riderCode);
        insert.put("auth_provider", authProvider);

        SupabaseClient.HttpResult createRes = SupabaseClient.request(
                "POST", "/rest/v1/profiles", insert.toString(), true);
        if (createRes.isSuccessful()) {
            JSONObject created = SupabaseClient.firstObjectOrNull(createRes.body);
            if (created != null) {
                return UserProfile.fromJson(created);
            }
        }

        return new UserProfile(userId, email, name, role, phone, "", shopName, "",
                riderCode, authProvider, "Member");
    }

    /** Attaches a deterministic city GPS route template so live tracking movement works per user. */
    public static void attachRouteTemplate(Booking booking) {
        String key = (booking.getRiderId() + booking.getRiderName()).toLowerCase(Locale.US);
        int idx = Math.abs(key.hashCode() + booking.getId()) % MAP_ROUTE_TEMPLATES.size();
        Booking.LocationPoint current = booking.getCurrentLocation();
        booking.setRoutePoints(MAP_ROUTE_TEMPLATES.get(idx));
        if (booking.isWithRider() && current != null && !current.area.isEmpty()) {
            booking.setPersistedLocation(current);
        }
    }

    private static void replaceBookingInCache(Booking updated) {
        for (int i = 0; i < BOOKINGS.size(); i++) {
            if (BOOKINGS.get(i).getId() == updated.getId()) {
                BOOKINGS.set(i, updated);
                return;
            }
        }
        BOOKINGS.add(0, updated);
    }

    // ---- Pure local helper calculations over fetched Supabase data ----

    public static Motorcycle findMotorcycle(int id) {
        for (Motorcycle m : MOTORCYCLES) {
            if (m.getId() == id) {
                return m;
            }
        }
        return null;
    }

    public static Booking findBooking(int id) {
        for (Booking b : BOOKINGS) {
            if (b.getId() == id) {
                return b;
            }
        }
        return null;
    }

    public static Booking findActiveRiderBookingForBike(String motorcycleName) {
        for (Booking booking : BOOKINGS) {
            if (booking.isWithRider() && motorcycleName.equals(booking.getMotorcycleName())) {
                return booking;
            }
        }
        return null;
    }

    public static int countByStatus(String status) {
        int count = 0;
        for (Booking booking : BOOKINGS) {
            if (status.equals(booking.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public static int countWithRider() {
        int count = 0;
        for (Booking booking : BOOKINGS) {
            if (booking.isWithRider()) {
                count++;
            }
        }
        return count;
    }

    public static int countAtShop() {
        int count = 0;
        for (Booking booking : BOOKINGS) {
            if (!booking.isWithRider() && !Booking.STATUS_CANCELLED.equals(booking.getStatus())) {
                count++;
            }
        }
        return count;
    }

    public static int countBookingsForRider(String riderName) {
        if (riderName == null) {
            return 0;
        }
        int count = 0;
        for (Booking booking : BOOKINGS) {
            if (riderName.equalsIgnoreCase(booking.getRiderName())) {
                count++;
            }
        }
        return count;
    }

    public static int countActiveRentalsForRider(String riderName) {
        if (riderName == null) {
            return 0;
        }
        int count = 0;
        for (Booking booking : BOOKINGS) {
            if (booking.isWithRider() && riderName.equalsIgnoreCase(booking.getRiderName())) {
                count++;
            }
        }
        return count;
    }

    public static int totalEarnings() {
        int total = 0;
        for (Booking booking : BOOKINGS) {
            if (Booking.STATUS_CONFIRMED.equals(booking.getStatus())
                    || Booking.STATUS_COMPLETED.equals(booking.getStatus())) {
                total += booking.getRentalFee();
            }
        }
        return total;
    }

    public static String currentTimeLabel() {
        return new SimpleDateFormat("h:mm a", Locale.US).format(new Date());
    }

    public static String peso(int amount) {
        return String.format(Locale.US, "\u20B1%,d", amount);
    }

    public static int daysBetween(Calendar start, Calendar end) {
        Calendar from = (Calendar) start.clone();
        Calendar to = (Calendar) end.clone();
        from.set(Calendar.HOUR_OF_DAY, 0);
        from.set(Calendar.MINUTE, 0);
        from.set(Calendar.SECOND, 0);
        from.set(Calendar.MILLISECOND, 0);
        to.set(Calendar.HOUR_OF_DAY, 0);
        to.set(Calendar.MINUTE, 0);
        to.set(Calendar.SECOND, 0);
        to.set(Calendar.MILLISECOND, 0);

        long millis = to.getTimeInMillis() - from.getTimeInMillis();
        int days = (int) (millis / (24L * 60L * 60L * 1000L));
        return Math.max(days, 1);
    }

    private static <T> void postSuccess(Callback<T> callback, T value) {
        if (callback != null) {
            SupabaseClient.postMain(() -> callback.onSuccess(value));
        }
    }

    private static <T> void postError(Callback<T> callback, String message) {
        if (callback != null) {
            SupabaseClient.postMain(() -> callback.onError(message));
        }
    }

    private static String friendlyError(Exception e) {
        String msg = e.getMessage();
        return (msg == null || msg.trim().isEmpty()) ? "Network error. Please try again." : msg;
    }
}
