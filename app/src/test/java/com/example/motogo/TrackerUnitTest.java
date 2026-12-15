package com.example.motogo;

import com.example.motogo.data.MotoGoRepository;
import com.example.motogo.model.Booking;
import com.example.motogo.model.UserProfile;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests verifying .env Supabase BuildConfig injection, empty initial state (no mock data),
 * and per-user motorcycle tracking custody transitions.
 */
public class TrackerUnitTest {

    @Test
    public void supabaseBuildConfigLoadedFromDotEnv() {
        assertTrue(BuildConfig.SUPABASE_URL.startsWith("https://"));
        assertTrue(BuildConfig.SUPABASE_URL.contains("supabase.co"));
        assertTrue(BuildConfig.SUPABASE_PUBLISHABLE_KEY.startsWith("sb_publishable_"));
    }

    @Test
    public void repositoryStartsWithoutHardcodedMockData() {
        assertTrue(MotoGoRepository.MOTORCYCLES.isEmpty());
        assertTrue(MotoGoRepository.BOOKINGS.isEmpty());
        assertTrue(MotoGoRepository.PROFILES.isEmpty());
        assertTrue(MotoGoRepository.SHOPS.isEmpty());
    }

    @Test
    public void profileCodesMatchRoles() {
        assertTrue(UserProfile.defaultCodeFor("abcd1234", UserProfile.ROLE_CUSTOMER)
                .startsWith("USR-"));
        assertTrue(UserProfile.defaultCodeFor("abcd1234", UserProfile.ROLE_SHOP_OWNER)
                .startsWith("SHOP-"));
        assertTrue(UserProfile.defaultCodeFor("abcd1234", UserProfile.ROLE_ADMIN)
                .startsWith("ADM-"));
    }

    @Test
    public void usernameNormalizesWithoutRequiringRealEmail() {
        assertEquals("juan@motogo.com", MotoGoRepository.normalizeAuthIdentifier("Juan"));
        assertEquals("shop_owner1@motogo.com",
                MotoGoRepository.normalizeAuthIdentifier(" shop_owner1 "));
        assertEquals("real@gmail.com",
                MotoGoRepository.normalizeAuthIdentifier("Real@Gmail.com"));
    }

    @Test
    public void custodyTransitionUpdatesLocationAndStatus() {
        Booking booking = new Booking(2001, "Honda PCX", "Albay Motors",
                "Dec 24, 2026", "Dec 26, 2026", 2, 2000, 1000, 3000,
                Booking.STATUS_CONFIRMED);
        booking.setRiderName("Elena Morales");
        booking.setRiderId("USR-E101");
        MotoGoRepository.attachRouteTemplate(booking);

        assertFalse(booking.isWithRider());
        assertEquals(Booking.TRACK_AT_SHOP, booking.getTrackerState());
        assertEquals(0.0, booking.getDistanceFromShopKm(), 0.001);
        assertEquals("TRK-2001", booking.getTrackerCode());

        booking.releaseToRider("10:00 AM");
        assertTrue(booking.isWithRider());
        assertEquals(Booking.TRACK_WITH_RIDER, booking.getTrackerState());
        String firstLocation = booking.getCurrentLocationLabel();
        assertNotEquals(booking.getShopHub().area, firstLocation);

        booking.advanceSimulatedLocation("10:05 AM");
        assertNotEquals(firstLocation, booking.getCurrentLocationLabel());
        assertEquals("10:05 AM", booking.getLastUpdated());

        booking.returnToShop(false, "10:15 AM");
        assertFalse(booking.isWithRider());
        assertEquals(Booking.STATUS_CONFIRMED, booking.getStatus());
        assertEquals(booking.getShopHub().area, booking.getCurrentLocationLabel());

        booking.releaseToRider("10:20 AM");
        booking.returnToShop(true, "5:00 PM");
        assertFalse(booking.isWithRider());
        assertEquals(Booking.STATUS_COMPLETED, booking.getStatus());
        assertEquals("5:00 PM", booking.getReturnedAt());
    }
}
