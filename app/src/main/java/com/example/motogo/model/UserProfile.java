package com.example.motogo.model;

import org.json.JSONObject;

/**
 * A user profile stored in Supabase public.profiles (Customer, Shop Owner, or Admin).
 */
public class UserProfile {

    public static final String ROLE_CUSTOMER = "customer";
    public static final String ROLE_SHOP_OWNER = "shop_owner";
    public static final String ROLE_ADMIN = "admin";

    public static final String AUTH_EMAIL = "Email";
    public static final String AUTH_GOOGLE = "Google";

    public final String id;
    public final String email;
    public String name;
    public final String role;
    public String phone;
    public String address;
    public String shopName;
    public String licenseNumber;
    public String riderCode;
    public String authProvider;
    public final String memberSince;

    public UserProfile(String id, String email, String name, String role,
                       String phone, String address, String shopName, String licenseNumber,
                       String riderCode, String authProvider, String memberSince) {
        this.id = id;
        this.email = email;
        this.name = name;
        this.role = role;
        this.phone = phone;
        this.address = address;
        this.shopName = shopName;
        this.licenseNumber = licenseNumber;
        this.riderCode = riderCode;
        this.authProvider = authProvider;
        this.memberSince = memberSince;
    }

    public String getRoleDisplay() {
        if (ROLE_SHOP_OWNER.equals(role)) {
            return "Shop Owner";
        } else if (ROLE_ADMIN.equals(role)) {
            return "Admin";
        }
        return "Customer";
    }

    public static UserProfile fromJson(JSONObject json) {
        String id = json.optString("id", "");
        String email = json.optString("email", "");
        String name = json.optString("name", "");
        if (name.isEmpty() && email.contains("@")) {
            name = email.substring(0, email.indexOf('@'));
        }
        String role = json.optString("role", ROLE_CUSTOMER);
        String phone = json.optString("phone", "");
        String address = json.optString("address", "");
        String shopName = json.optString("shop_name", "");
        String license = json.optString("license_number", "");
        String riderCode = json.optString("rider_code", "");
        if (riderCode.isEmpty()) {
            riderCode = defaultCodeFor(id, role);
        }
        String authProvider = json.optString("auth_provider", AUTH_EMAIL);
        String createdAt = json.optString("created_at", "");
        String memberSince = createdAt.length() >= 10 ? createdAt.substring(0, 10) : "Member";

        return new UserProfile(id, email, name, role, phone, address, shopName,
                license, riderCode, authProvider, memberSince);
    }

    public static String defaultCodeFor(String uuid, String role) {
        String suffix = uuid != null && uuid.length() >= 4
                ? uuid.replace("-", "").substring(0, 4).toUpperCase()
                : "0001";
        if (ROLE_SHOP_OWNER.equals(role)) {
            return "SHOP-" + suffix;
        } else if (ROLE_ADMIN.equals(role)) {
            return "ADM-" + suffix;
        }
        return "USR-" + suffix;
    }
}
