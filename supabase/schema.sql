-- MotoGo Supabase Schema
-- Run this SQL once in your Supabase Dashboard -> SQL Editor.

-- 1. Profiles (extends auth.users)
create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    email text not null,
    name text not null,
    role text not null default 'customer' check (role in ('customer', 'shop_owner', 'admin')),
    phone text not null default '',
    address text not null default '',
    shop_name text not null default '',
    license_number text not null default '',
    rider_code text not null default '',
    auth_provider text not null default 'Email',
    created_at timestamptz not null default now()
);

-- 2. Shops
create table if not exists public.shops (
    id serial primary key,
    owner_id uuid references public.profiles(id) on delete set null,
    name text not null unique,
    city text not null default 'Naga City',
    hub_area text not null default '',
    latitude double precision not null default 13.6218,
    longitude double precision not null default 123.1948,
    map_x real not null default 0.22,
    map_y real not null default 0.52,
    created_at timestamptz not null default now()
);

-- 3. Motorcycles
create table if not exists public.motorcycles (
    id serial primary key,
    shop_id int references public.shops(id) on delete set null,
    name text not null,
    type text not null default 'Scooter',
    engine_cc text not null default '125cc',
    transmission text not null default 'Automatic',
    fuel_type text not null default 'Gasoline',
    location text not null default 'Naga City',
    shop_name text not null,
    description text not null default '',
    price_per_day int not null default 700,
    security_deposit int not null default 1000,
    rating double precision not null default 4.8,
    created_at timestamptz not null default now()
);

-- 4. Bookings + Unique Per-User Motorcycle Tracking
create table if not exists public.bookings (
    id serial primary key,
    motorcycle_id int references public.motorcycles(id) on delete set null,
    motorcycle_name text not null,
    shop_name text not null,
    rider_user_id uuid references public.profiles(id) on delete set null,
    rider_name text not null,
    rider_code text not null,
    pickup_date text not null,
    return_date text not null,
    days int not null default 1,
    rental_fee int not null default 0,
    deposit int not null default 1000,
    total int not null default 0,
    status text not null default 'Pending' check (status in ('Pending', 'Confirmed', 'Completed', 'Cancelled')),
    with_rider boolean not null default false,
    current_area text not null default '',
    current_lat double precision not null default 13.6218,
    current_lng double precision not null default 123.1948,
    map_x real not null default 0.22,
    map_y real not null default 0.52,
    shop_area text not null default '',
    shop_lat double precision not null default 13.6218,
    shop_lng double precision not null default 123.1948,
    shop_map_x real not null default 0.22,
    shop_map_y real not null default 0.52,
    last_updated text not null default '',
    released_at text not null default '',
    returned_at text not null default '',
    created_at timestamptz not null default now()
);

-- Auto-create profile row when a user signs up via Email or Google OAuth
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
as $$
declare
    v_role text;
    v_name text;
    v_shop text;
    v_code text;
    v_provider text;
begin
    v_role := coalesce(new.raw_user_meta_data->>'role', 'customer');
    if v_role not in ('customer', 'shop_owner', 'admin') then
        v_role := 'customer';
    end if;

    v_name := coalesce(
        nullif(new.raw_user_meta_data->>'name', ''),
        nullif(new.raw_user_meta_data->>'full_name', ''),
        split_part(coalesce(new.email, 'user'), '@', 1)
    );
    v_shop := coalesce(new.raw_user_meta_data->>'shop_name', '');
    v_provider := case
        when coalesce(new.raw_app_meta_data->>'provider', 'email') = 'google' then 'Google'
        else 'Email'
    end;

    if v_role = 'shop_owner' then
        v_code := 'SHOP-' || upper(substr(replace(new.id::text, '-', ''), 1, 4));
    elsif v_role = 'admin' then
        v_code := 'ADM-' || upper(substr(replace(new.id::text, '-', ''), 1, 4));
    else
        v_code := 'USR-' || upper(substr(replace(new.id::text, '-', ''), 1, 4));
    end if;

    insert into public.profiles (id, email, name, role, phone, shop_name, rider_code, auth_provider)
    values (
        new.id,
        coalesce(new.email, ''),
        v_name,
        v_role,
        coalesce(new.raw_user_meta_data->>'phone', ''),
        v_shop,
        v_code,
        v_provider
    )
    on conflict (id) do nothing;

    if v_role = 'shop_owner' and v_shop <> '' then
        insert into public.shops (owner_id, name, hub_area)
        values (new.id, v_shop, v_shop || ' Hub')
        on conflict (name) do nothing;
    end if;

    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute procedure public.handle_new_user();

-- Row Level Security
alter table public.profiles enable row level security;
alter table public.shops enable row level security;
alter table public.motorcycles enable row level security;
alter table public.bookings enable row level security;

-- Authenticated policies (drop first so this script can be re-run safely)
drop policy if exists "Authenticated users can read profiles" on public.profiles;
create policy "Authenticated users can read profiles"
    on public.profiles for select to authenticated using (true);
drop policy if exists "Users can insert own profile" on public.profiles;
create policy "Users can insert own profile"
    on public.profiles for insert to authenticated with check (auth.uid() = id);
drop policy if exists "Users can update own profile" on public.profiles;
create policy "Users can update own profile"
    on public.profiles for update to authenticated using (auth.uid() = id);

drop policy if exists "Authenticated users can read shops" on public.shops;
create policy "Authenticated users can read shops"
    on public.shops for select to authenticated using (true);
drop policy if exists "Authenticated users can insert shops" on public.shops;
create policy "Authenticated users can insert shops"
    on public.shops for insert to authenticated with check (true);
drop policy if exists "Owners can update shops" on public.shops;
create policy "Owners can update shops"
    on public.shops for update to authenticated using (true);

drop policy if exists "Authenticated users can read motorcycles" on public.motorcycles;
create policy "Authenticated users can read motorcycles"
    on public.motorcycles for select to authenticated using (true);
drop policy if exists "Authenticated users can manage motorcycles" on public.motorcycles;
create policy "Authenticated users can manage motorcycles"
    on public.motorcycles for insert to authenticated with check (true);
drop policy if exists "Authenticated users can update motorcycles" on public.motorcycles;
create policy "Authenticated users can update motorcycles"
    on public.motorcycles for update to authenticated using (true);

drop policy if exists "Authenticated users can read bookings" on public.bookings;
create policy "Authenticated users can read bookings"
    on public.bookings for select to authenticated using (true);
drop policy if exists "Authenticated users can create bookings" on public.bookings;
create policy "Authenticated users can create bookings"
    on public.bookings for insert to authenticated with check (true);
drop policy if exists "Authenticated users can update bookings" on public.bookings;
create policy "Authenticated users can update bookings"
    on public.bookings for update to authenticated using (true);

-- Optional: confirm any previously registered unconfirmed accounts immediately
update auth.users
set email_confirmed_at = now()
where email_confirmed_at is null;
