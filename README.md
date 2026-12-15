# MotoGo

**Rent a ride. Go anywhere.**

MotoGo is an Android motorcycle rental and live fleet-tracking application built with Java, Material 3, and **Supabase** (Auth + PostgREST). It supports three user roles—**Customer**, **Shop Owner**, and **Admin**—inside a single-shell architecture with a stationary global bottom navigation bar.

---

## Features

### Customer
- **Browse & Search Motorcycles** – Filter live listings from Supabase by model, type, engine size, or city.
- **Motorcycle Details & Booking** – View specifications, daily rates, security deposit, and book with interactive pickup/return date pickers and live price calculation.
- **Booked Motorcycle Tracker** – Track each booked motorcycle's live status (`Pending`, `Confirmed`, `With rider`, `At shop`, `Completed`), GPS coordinates, distance from shop, route trail on a custom map, and 4-step rental timeline.
- **Editable Profile** – Manage name, phone, address, and driver's license number.

### Shop Owner
- **Dashboard & Shop Actions** – Live totals for listed motorcycles, pending/confirmed bookings, and rental earnings.
- **Full-Screen Motorcycle Listings** – Dedicated **Add Motorcycle** screen to publish new motorcycles directly to Supabase, plus live custody badges in **Manage Motorcycles**.
- **Booking & Request Management** – Accept or cancel pending requests and view full booking breakdowns.
- **Motor Custody & Per-User Tracker Hub** – Manage whether each booked motorcycle is **At shop** or **With rider** (`Release to Rider`, `Mark as Returned`, `Set Back to At Shop`), search uniquely by rider name, User ID (`USR-xxxx`), Tracker ID (`TRK-xx`), or bike, view all active riders simultaneously on the **Active Riders Live Map**, and inspect or update individual rider locations.
- **Editable Shop Profile** – Update owner details and shop name.

### Admin
- **Platform Overview** – Live counts for registered users, shops, listed motorcycles, and bookings.
- **Management Lists** – Browse all users (with role & unique ID), shops, motorcycles, and bookings with custody status.
- **Admin Profile** – View and update admin account details.

### Authentication & Architecture
- **Supabase Auth** – Username or email login/registration, persistent session restoration, and Google OAuth (`motogo://auth/callback`).
- **Global Stationary Bottom Navigation** – One shared `BaseNavHostActivity` shell (`activity_nav_host.xml`) per role swaps content `Fragment`s above a fixed bottom bar with no navbar animation.

---

## Tech Stack

- **Language:** Java 11
- **UI:** Android Views, Material 3 (`com.google.android.material`), ConstraintLayout, custom `Canvas` map (`TrackerMapView`)
- **Build System:** Gradle Kotlin DSL (`compileSdk 37`, `minSdk 23`, `targetSdk 37`)
- **Backend:** Supabase Auth & PostgREST (`HttpURLConnection` + `org.json`)

---

## Project Structure

```text
MotoGo2/
├── app/src/main/java/com/example/motogo/
│   ├── LoginActivity.java          # Email/username login & Google OAuth callback
│   ├── RegisterActivity.java       # Customer & Shop Owner registration
│   ├── BaseNavHostActivity.java    # Stationary global bottom-nav host shell
│   ├── CustomerHomeActivity.java   # Customer host (Home, Bookings, Profile)
│   ├── ShopOwnerActivity.java      # Shop host (Dashboard, Bookings, Requests, Tracker, Profile)
│   ├── AdminActivity.java          # Admin host (Dashboard, Users, Bookings, Profile)
│   ├── adapter/                    # List adapters (Motorcycle, Booking, Tracker, DetailRow)
│   ├── data/                       # SupabaseClient & MotoGoRepository
│   ├── fragment/                   # All hosted screen components
│   ├── model/                      # Booking, Motorcycle, Shop, UserProfile
│   └── ui/                         # BottomNav, TrackerMapView, DetailRow, NavTabAware
├── supabase/
│   └── schema.sql                  # Supabase tables, profile trigger, and RLS policies
├── .env.example                    # Environment variable template
└── app/build.gradle.kts            # Reads .env and injects public keys into BuildConfig
```

---

## Setup Instructions

### 1. Configure Environment Variables
Copy `.env.example` to `.env` in the project root and fill in your Supabase credentials:

```env
NEXT_PUBLIC_SUPABASE_URL=https://your-project-ref.supabase.co
NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY=<your-supabase-publishable-key>
SUPABASE_SECRET_KEY=<your-supabase-secret-key>
GOOGLE_OAUTH_CLIENT_ID=<your-google-oauth-client-id>
GOOGLE_OAUTH_CLIENT_SECRET=<your-google-oauth-client-secret>
```

> **Note:** `.env` is gitignored. Only `NEXT_PUBLIC_SUPABASE_URL` and `NEXT_PUBLIC_SUPABASE_PUBLISHABLE_KEY` are injected into Android `BuildConfig`; secret keys are never bundled into the APK.

### 2. Initialize Supabase Database
1. Open your **Supabase Dashboard → SQL Editor**.
2. Paste and run [`supabase/schema.sql`](supabase/schema.sql) to create the `profiles`, `shops`, `motorcycles`, and `bookings` tables, the `on_auth_user_created` trigger, and Row Level Security policies.

### 3. Configure Supabase Authentication
- **Username / Unverified Testing (optional):** Under **Authentication → Providers → Email**, toggle **Confirm email** off if you want newly registered users to sign in immediately without email verification.
- **Google OAuth:**
  1. In Google Cloud Console, create a Web OAuth 2.0 Client ID with:
     - Authorized JavaScript origin: `https://<your-project-ref>.supabase.co`
     - Authorized redirect URI: `https://<your-project-ref>.supabase.co/auth/v1/callback`
  2. In **Supabase Dashboard → Authentication → Providers → Google**, enable Google and paste your Client ID and Client Secret.
  3. In **Supabase Dashboard → Authentication → URL Configuration → Redirect URLs**, add `motogo://auth/callback`.

### 4. Build & Run
Open the project in **Android Studio** or run from the command line:

```bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest
```

On Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug testDebugUnitTest
```
