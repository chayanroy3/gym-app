-- Forge Gym online schema
-- Multi-role, one-gym-friendly design for Supabase Free.
-- Run as one migration in the Supabase SQL editor or with `supabase db push`.

create extension if not exists pgcrypto;

do $$ begin
  create type public.app_role as enum ('owner', 'member');
exception when duplicate_object then null;
end $$;

create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  full_name text not null default '',
  phone text,
  avatar_path text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.gyms (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null references auth.users(id) on delete restrict,
  name text not null,
  timezone text not null default 'Asia/Kolkata',
  created_at timestamptz not null default now(),
  unique (owner_id)
);

create table if not exists public.gym_users (
  gym_id uuid not null references public.gyms(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  role public.app_role not null,
  created_at timestamptz not null default now(),
  primary key (gym_id, user_id)
);

create table if not exists public.members (
  id uuid primary key default gen_random_uuid(),
  gym_id uuid not null references public.gyms(id) on delete cascade,
  auth_user_id uuid references auth.users(id) on delete set null,
  local_id bigint,
  full_name text not null,
  age smallint check (age between 14 and 100),
  phone text not null,
  whatsapp text,
  plan_name text not null default 'Monthly',
  joined_at timestamptz not null default now(),
  active boolean not null default true,
  updated_at timestamptz not null default now(),
  deleted_at timestamptz,
  unique (gym_id, auth_user_id)
);

create table if not exists public.billing_plans (
  id uuid primary key default gen_random_uuid(),
  gym_id uuid not null references public.gyms(id) on delete cascade,
  name text not null,
  duration_months smallint not null check (duration_months > 0),
  price_paise bigint not null check (price_paise >= 0),
  active boolean not null default true,
  updated_at timestamptz not null default now(),
  unique (gym_id, name)
);

create table if not exists public.subscriptions (
  id uuid primary key default gen_random_uuid(),
  gym_id uuid not null references public.gyms(id) on delete cascade,
  member_id uuid not null references public.members(id) on delete cascade,
  plan_id uuid references public.billing_plans(id) on delete set null,
  plan_name text not null,
  amount_due_paise bigint not null check (amount_due_paise >= 0),
  starts_on date not null,
  ends_on date not null check (ends_on >= starts_on),
  status text not null default 'active' check (status in ('active', 'expired', 'paused', 'cancelled')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.payments (
  id uuid primary key default gen_random_uuid(),
  gym_id uuid not null references public.gyms(id) on delete cascade,
  member_id uuid not null references public.members(id) on delete restrict,
  member_name text not null,
  subscription_id uuid references public.subscriptions(id) on delete set null,
  local_id bigint,
  amount_paise bigint not null check (amount_paise > 0),
  medium text not null check (medium in ('UPI', 'Cash', 'Card', 'Bank')),
  status text not null default 'paid' check (status in ('paid', 'refunded', 'void')),
  reference text,
  paid_at timestamptz not null default now(),
  recorded_by uuid not null default auth.uid() references auth.users(id),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz
);

create table if not exists public.attendance_sessions (
  id uuid primary key default gen_random_uuid(),
  gym_id uuid not null references public.gyms(id) on delete cascade,
  member_id uuid not null references public.members(id) on delete cascade,
  member_name text not null,
  local_id bigint,
  check_in_at timestamptz not null default now(),
  check_out_at timestamptz check (check_out_at is null or check_out_at >= check_in_at),
  source text not null default 'member' check (source in ('member', 'owner', 'import')),
  created_by uuid not null default auth.uid() references auth.users(id),
  modified_by uuid references auth.users(id),
  modification_reason text,
  updated_at timestamptz not null default now(),
  deleted_at timestamptz
);

-- A member cannot have two open visits. This also makes double taps idempotent.
create unique index if not exists attendance_one_open_session
on public.attendance_sessions(member_id) where check_out_at is null and deleted_at is null;

create table if not exists public.attendance_audit (
  id bigint generated always as identity primary key,
  gym_id uuid not null references public.gyms(id) on delete cascade,
  attendance_id uuid not null references public.attendance_sessions(id) on delete cascade,
  actor_id uuid references auth.users(id) on delete set null,
  old_values jsonb not null,
  new_values jsonb not null,
  reason text,
  changed_at timestamptz not null default now()
);

create table if not exists public.gym_settings (
  gym_id uuid primary key references public.gyms(id) on delete cascade,
  reminder_template text not null default 'Hi {name}, your gym payment is due on {date}.',
  reminder_days_before smallint not null default 3 check (reminder_days_before between 0 and 30),
  updated_at timestamptz not null default now()
);

create table if not exists public.member_invites (
  id uuid primary key default gen_random_uuid(),
  gym_id uuid not null references public.gyms(id) on delete cascade,
  member_id uuid not null references public.members(id) on delete cascade,
  email text not null,
  invited_by uuid not null default auth.uid() references auth.users(id),
  accepted_at timestamptz,
  expires_at timestamptz not null default (now() + interval '7 days'),
  created_at timestamptz not null default now(),
  unique (gym_id, email)
);

create table if not exists public.reminder_jobs (
  id uuid primary key default gen_random_uuid(),
  gym_id uuid not null references public.gyms(id) on delete cascade,
  subscription_id uuid not null references public.subscriptions(id) on delete cascade,
  member_id uuid not null references public.members(id) on delete cascade,
  scheduled_for date not null,
  status text not null default 'pending' check (status in ('pending', 'sent', 'failed')),
  attempts smallint not null default 0,
  last_error text,
  sent_at timestamptz,
  created_at timestamptz not null default now(),
  unique (subscription_id, scheduled_for)
);

create index if not exists gym_users_user_idx on public.gym_users(user_id, gym_id);
create index if not exists members_gym_active_idx on public.members(gym_id, active) where deleted_at is null;
create index if not exists payments_gym_paid_idx on public.payments(gym_id, paid_at desc) where deleted_at is null;
create index if not exists subscriptions_member_idx on public.subscriptions(member_id, ends_on desc);
create index if not exists attendance_gym_checkin_idx on public.attendance_sessions(gym_id, check_in_at desc) where deleted_at is null;
create index if not exists attendance_member_checkin_idx on public.attendance_sessions(member_id, check_in_at desc) where deleted_at is null;
create index if not exists reminder_jobs_pending_idx on public.reminder_jobs(status, scheduled_for) where status = 'pending';

-- Security helpers keep RLS policies short and consistent.
create or replace function public.is_gym_owner(target_gym uuid)
returns boolean language sql stable security definer set search_path = '' as $$
  select exists (
    select 1 from public.gym_users gu
    where gu.gym_id = target_gym and gu.user_id = (select auth.uid()) and gu.role = 'owner'
  );
$$;

create or replace function public.is_gym_user(target_gym uuid)
returns boolean language sql stable security definer set search_path = '' as $$
  select exists (
    select 1 from public.gym_users gu
    where gu.gym_id = target_gym and gu.user_id = (select auth.uid())
  );
$$;

create or replace function public.is_own_member(target_member uuid)
returns boolean language sql stable security definer set search_path = '' as $$
  select exists (
    select 1 from public.members m
    where m.id = target_member and m.auth_user_id = (select auth.uid()) and m.deleted_at is null
  );
$$;

revoke all on function public.is_gym_owner(uuid) from public;
revoke all on function public.is_gym_user(uuid) from public;
revoke all on function public.is_own_member(uuid) from public;
grant execute on function public.is_gym_owner(uuid), public.is_gym_user(uuid), public.is_own_member(uuid) to authenticated;

-- Create a safe API profile for each Auth account. Roles are never trusted from user metadata.
create or replace function public.handle_new_auth_user()
returns trigger language plpgsql security definer set search_path = '' as $$
begin
  insert into public.profiles (id, full_name)
  values (new.id, coalesce(new.raw_user_meta_data ->> 'full_name', ''))
  on conflict (id) do nothing;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created after insert on auth.users
for each row execute procedure public.handle_new_auth_user();

insert into public.profiles (id, full_name)
select id, coalesce(raw_user_meta_data ->> 'full_name', '') from auth.users
on conflict (id) do nothing;

-- The owner mapping and default settings are created atomically with a gym.
create or replace function public.handle_new_gym()
returns trigger language plpgsql security definer set search_path = '' as $$
begin
  insert into public.gym_users (gym_id, user_id, role) values (new.id, new.owner_id, 'owner');
  insert into public.gym_settings (gym_id) values (new.id);
  return new;
end;
$$;

drop trigger if exists on_gym_created on public.gyms;
create trigger on_gym_created after insert on public.gyms
for each row execute procedure public.handle_new_gym();

-- Members may only add their own exit time. Owners can correct either time with a reason.
create or replace function public.guard_attendance_update()
returns trigger language plpgsql security definer set search_path = '' as $$
begin
  if public.is_gym_owner(old.gym_id) then
    if (new.check_in_at, new.check_out_at) is distinct from (old.check_in_at, old.check_out_at)
       and coalesce(trim(new.modification_reason), '') = '' then
      raise exception 'A reason is required when an owner changes attendance times';
    end if;
    new.modified_by := auth.uid();
  elsif public.is_own_member(old.member_id) then
    if old.check_out_at is not null then raise exception 'A completed session cannot be changed by a member'; end if;
    if new.gym_id is distinct from old.gym_id
       or new.member_id is distinct from old.member_id
       or new.check_in_at is distinct from old.check_in_at
       or new.source is distinct from old.source
       or new.created_by is distinct from old.created_by
       or new.deleted_at is distinct from old.deleted_at
       or new.modification_reason is distinct from old.modification_reason then
      raise exception 'Members may only set their own exit time';
    end if;
    if new.check_out_at is null or new.check_out_at < old.check_in_at then raise exception 'Invalid exit time'; end if;
    new.modified_by := auth.uid();
  else
    raise exception 'Not authorized to update this attendance session';
  end if;
  new.updated_at := now();
  return new;
end;
$$;

drop trigger if exists attendance_update_guard on public.attendance_sessions;
create trigger attendance_update_guard before update on public.attendance_sessions
for each row execute procedure public.guard_attendance_update();

create or replace function public.audit_attendance_update()
returns trigger language plpgsql security definer set search_path = '' as $$
begin
  insert into public.attendance_audit (gym_id, attendance_id, actor_id, old_values, new_values, reason)
  values (new.gym_id, new.id, auth.uid(), to_jsonb(old), to_jsonb(new), new.modification_reason);
  return new;
end;
$$;

drop trigger if exists attendance_update_audit on public.attendance_sessions;
create trigger attendance_update_audit after update on public.attendance_sessions
for each row execute procedure public.audit_attendance_update();

alter table public.profiles enable row level security;
alter table public.gyms enable row level security;
alter table public.gym_users enable row level security;
alter table public.members enable row level security;
alter table public.billing_plans enable row level security;
alter table public.subscriptions enable row level security;
alter table public.payments enable row level security;
alter table public.attendance_sessions enable row level security;
alter table public.attendance_audit enable row level security;
alter table public.gym_settings enable row level security;
alter table public.member_invites enable row level security;
alter table public.reminder_jobs enable row level security;

create policy "read own or same-gym profiles" on public.profiles for select to authenticated
using (id = (select auth.uid()) or exists (
  select 1 from public.gym_users mine join public.gym_users theirs using (gym_id)
  where mine.user_id = (select auth.uid()) and theirs.user_id = profiles.id
));
create policy "update own profile" on public.profiles for update to authenticated
using (id = (select auth.uid())) with check (id = (select auth.uid()));

create policy "create own gym" on public.gyms for insert to authenticated
with check (owner_id = (select auth.uid()));
create policy "gym users read gym" on public.gyms for select to authenticated
using (public.is_gym_user(id) or owner_id = (select auth.uid()));
create policy "owner updates gym" on public.gyms for update to authenticated
using (public.is_gym_owner(id)) with check (public.is_gym_owner(id));

create policy "gym users read memberships" on public.gym_users for select to authenticated
using (public.is_gym_user(gym_id));
create policy "owner manages memberships" on public.gym_users for all to authenticated
using (public.is_gym_owner(gym_id)) with check (public.is_gym_owner(gym_id));

create policy "owner manages members" on public.members for all to authenticated
using (public.is_gym_owner(gym_id)) with check (public.is_gym_owner(gym_id));
create policy "member reads own profile" on public.members for select to authenticated
using (auth_user_id = (select auth.uid()) and deleted_at is null);

create policy "gym users read plans" on public.billing_plans for select to authenticated
using (public.is_gym_user(gym_id));
create policy "owner manages plans" on public.billing_plans for all to authenticated
using (public.is_gym_owner(gym_id)) with check (public.is_gym_owner(gym_id));

create policy "owner manages subscriptions" on public.subscriptions for all to authenticated
using (public.is_gym_owner(gym_id)) with check (public.is_gym_owner(gym_id));
create policy "member reads own subscriptions" on public.subscriptions for select to authenticated
using (public.is_own_member(member_id));

create policy "owner manages payments" on public.payments for all to authenticated
using (public.is_gym_owner(gym_id)) with check (public.is_gym_owner(gym_id));
create policy "member reads own payments" on public.payments for select to authenticated
using (public.is_own_member(member_id) and deleted_at is null);

create policy "owner reads attendance" on public.attendance_sessions for select to authenticated
using (public.is_gym_owner(gym_id) and deleted_at is null);
create policy "member reads own attendance" on public.attendance_sessions for select to authenticated
using (public.is_own_member(member_id) and deleted_at is null);
create policy "owner creates attendance" on public.attendance_sessions for insert to authenticated
with check (public.is_gym_owner(gym_id));
create policy "member checks in" on public.attendance_sessions for insert to authenticated
with check (
  public.is_own_member(member_id) and public.is_gym_user(gym_id)
  and check_out_at is null and source = 'member' and created_by = (select auth.uid())
);
create policy "owner edits attendance" on public.attendance_sessions for update to authenticated
using (public.is_gym_owner(gym_id)) with check (public.is_gym_owner(gym_id));
create policy "member checks out" on public.attendance_sessions for update to authenticated
using (public.is_own_member(member_id)) with check (public.is_own_member(member_id));

create policy "owner reads attendance audit" on public.attendance_audit for select to authenticated
using (public.is_gym_owner(gym_id));

create policy "gym users read settings" on public.gym_settings for select to authenticated
using (public.is_gym_user(gym_id));
create policy "owner manages settings" on public.gym_settings for all to authenticated
using (public.is_gym_owner(gym_id)) with check (public.is_gym_owner(gym_id));

create policy "owner manages invites" on public.member_invites for all to authenticated
using (public.is_gym_owner(gym_id)) with check (public.is_gym_owner(gym_id));

create policy "owner reads reminder jobs" on public.reminder_jobs for select to authenticated
using (public.is_gym_owner(gym_id));

-- Cron calls this once daily. Re-running it is safe because of the unique key.
create or replace function public.queue_due_payment_reminders()
returns integer language plpgsql security definer set search_path = '' as $$
declare inserted_count integer;
begin
  insert into public.reminder_jobs (gym_id, subscription_id, member_id, scheduled_for)
  select s.gym_id, s.id, s.member_id, current_date
  from public.subscriptions s
  join public.gym_settings gs on gs.gym_id = s.gym_id
  where s.status = 'active'
    and s.ends_on = current_date + gs.reminder_days_before
  on conflict (subscription_id, scheduled_for) do nothing;
  get diagnostics inserted_count = row_count;
  return inserted_count;
end;
$$;
revoke all on function public.queue_due_payment_reminders() from public, anon, authenticated;

grant usage on schema public to authenticated;
grant select, insert, update, delete on all tables in schema public to authenticated;
grant usage, select on all sequences in schema public to authenticated;
revoke all on all tables in schema public from anon;

-- Small private avatar bucket. Storage counts against the Free plan's 1 GB quota.
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('member-avatars', 'member-avatars', false, 2097152, array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do nothing;

create policy "gym users read member avatars" on storage.objects for select to authenticated
using (
  bucket_id = 'member-avatars'
  and public.is_gym_user(((storage.foldername(name))[1])::uuid)
);
create policy "users upload own avatar" on storage.objects for insert to authenticated
with check (
  bucket_id = 'member-avatars'
  and (storage.foldername(name))[2] = (select auth.uid())::text
  and public.is_gym_user(((storage.foldername(name))[1])::uuid)
);
create policy "users update own avatar" on storage.objects for update to authenticated
using (bucket_id = 'member-avatars' and (storage.foldername(name))[2] = (select auth.uid())::text)
with check (bucket_id = 'member-avatars' and (storage.foldername(name))[2] = (select auth.uid())::text);

-- Low-volume Postgres Changes is sufficient for this <200-member app.
do $$ begin
  alter publication supabase_realtime add table public.attendance_sessions;
exception when duplicate_object then null;
end $$;
do $$ begin
  alter publication supabase_realtime add table public.payments;
exception when duplicate_object then null;
end $$;
do $$ begin
  alter publication supabase_realtime add table public.members;
exception when duplicate_object then null;
end $$;
