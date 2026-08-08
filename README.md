# Forge Gym Android

Native, role-aware gym management for one small gym. The owner gets the full dashboard; members get a focused self check-in/check-out experience. Supabase is the shared online source of truth and Room remains the fast offline cache.

## Included product

### Owner

- Email/owner-ID password login and Google OAuth through Supabase Auth
- Home KPIs, quick member/payment entry, and real half-hour attendance occupancy
- Search, sort, and filters for members and payments
- Call and WhatsApp shortcuts
- Today/month/year revenue with a real monthly chart
- Attendance history with owner correction, mandatory correction reason, and cloud audit trail
- Reminder template, plan prices, CSV share/export, dark mode, and logout

### Member

- Role-resolved login through the same Supabase project
- One-tap check-in and check-out
- Server-enforced prevention of two open sessions
- Recent attendance and visit duration
- Access only to their own member, subscription, payment, and attendance rows

The login screen also has owner/member preview buttons so the UI remains reviewable before production accounts are provisioned.

## Stack

- Kotlin, Jetpack Compose, Material 3, Navigation Compose
- Room + DataStore for local-first responsiveness
- Supabase Kotlin client: Auth, PostgREST, Realtime, Storage, Functions
- Supabase Postgres with row-level security and an append-only attendance audit
- Edge Functions for member invitations and payment-reminder delivery
- Cron + Vault for scheduled reminder jobs

The app uses translucent fills and borders instead of real-time blur, Canvas charts instead of a charting SDK, 180–240 ms navigation fades, R8, and resource shrinking. That keeps the UI suitable for mid-budget Android phones.

## Supabase environment

The build reads these existing values from the untracked `.env.supabase` file:

```properties
SUPABASE_URL=...
SUPABASE_PUBLISHABLE_KEY=...
```

`SUPABASE_SECRET_KEY` is intentionally never read by Gradle and never included in `BuildConfig` or the APK. Secret/service-role credentials belong only in Supabase Edge Functions and deployment tooling.

You can alternatively set public values in untracked `local.properties`:

```properties
SUPABASE_URL=https://PROJECT_REF.supabase.co
SUPABASE_PUBLISHABLE_KEY=sb_publishable_...
GOOGLE_WEB_CLIENT_ID=...
```

## Deploy the online schema

The connected project currently needs the database migration applied before online login/data flows can work.

1. Run [`supabase/schema.sql`](supabase/schema.sql) in the Supabase SQL editor, or copy it into a Supabase CLI migration and run `supabase db push`.
2. Enable Email and Google in Authentication providers.
3. Add `forgegym://auth` to Auth redirect URLs.
4. Create the first owner in Authentication, then bootstrap the gym in SQL:

```sql
insert into public.gyms (owner_id, name)
select id, 'Forge Gym'
from auth.users
where email = 'OWNER_EMAIL';

insert into public.billing_plans (gym_id, name, duration_months, price_paise)
select id, 'Monthly', 1, 150000 from public.gyms
union all
select id, 'Quarterly', 3, 400000 from public.gyms
union all
select id, 'Annual', 12, 1200000 from public.gyms;
```

5. Deploy the Edge Functions:

```bash
supabase functions deploy invite-member
supabase functions deploy send-payment-reminders --no-verify-jwt
```

6. Configure a delivery provider webhook as an Edge Function secret, then run [`supabase/cron.sql`](supabase/cron.sql) if automated reminders are wanted.

An owner-ID login maps `owner123` to the provisioned Auth email `owner123@owner.forgegym.app`. Normal email login is recommended unless aliases are created deliberately.

## Data and security model

```text
Compose UI
   ↓
GymViewModel
   ↓
GymRepository ── Room/DataStore (instant UI + offline writes)
   ↓
SupabaseBackend ── Auth / PostgREST / Realtime / Storage / Functions
   ↓
Postgres RLS + attendance update guard + audit trigger
```

- New local rows receive client UUIDs, making retries idempotent across owner/member devices.
- Pending writes are pushed after local persistence; cloud snapshots merge back into Room.
- Realtime listens only to members, payments, and attendance, then refreshes the RLS-filtered snapshot.
- Money is stored as integer paise.
- Members can insert only their own open attendance row and can update only its exit time.
- Owners can correct attendance times only with a reason; every update writes old/new JSON into `attendance_audit`.
- The private `member-avatars` bucket allows 2 MB JPEG/PNG/WebP files under per-user paths.

## Build and verify

Use JDK 17:

```bash
./gradlew lintDebug testDebugUnitTest assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Free-tier choices

For this single-gym workload, the useful free capabilities are Auth, 500 MB Postgres, the generated Data API, RLS, Realtime, 1 GB private Storage, Edge Functions, Cron, Vault, and database webhooks. Presence is intentionally not used for attendance: durable check-in rows are auditable and do not confuse “app online” with “physically in the gym.”

Keep in mind that free projects may pause after inactivity and do not provide production uptime SLAs or point-in-time recovery. Export important records regularly; the built-in CSV share is available under More.

