-- ============================================================
-- Majedify — XML Preset Hub (Supabase Schema + RLS + Storage)
-- Paste and run this entire script in your Supabase SQL Editor.
-- ============================================================

create extension if not exists pgcrypto;

-- 1. Single Authorized Admin helper (checks authenticated user email)
-- Change the email below if you use a different admin account.
create or replace function public.is_majedify_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select lower(coalesce(auth.jwt() ->> 'email', '')) = 'majedbhuya@gmail.com';
$$;

-- 2. Categories table
create table if not exists public.categories (
  id uuid primary key default gen_random_uuid(),
  slug text unique not null,
  name_en text not null,
  name_bn text not null,
  sort_order int not null default 0,
  created_at timestamptz not null default now()
);

-- Seed the 7 Majedify categories
insert into public.categories (slug, name_en, name_bn, sort_order) values
  ('shake-effect', 'Shake Effect', 'শেক ইফেক্ট', 1),
  ('velocity', 'Velocity', 'ভেলোসিটি', 2),
  ('lyrics', 'Lyrics', 'লিরিক্স', 3),
  ('trending', 'Trending', 'ট্রেন্ডিং', 4),
  ('presets', 'Presets', 'প্রিসেটস', 5),
  ('transitions', 'Transitions', 'ট্রানজিশন', 6),
  ('other-effects', 'Other Effects', 'অন্যান্য ইফেক্ট', 7)
on conflict (slug) do update set
  name_en = excluded.name_en,
  name_bn = excluded.name_bn,
  sort_order = excluded.sort_order;

-- 3. Projects table
create table if not exists public.projects (
  id uuid primary key default gen_random_uuid(),
  title text not null check (char_length(trim(title)) between 1 and 140),
  description text not null default '',
  category_slug text not null references public.categories(slug) on update cascade,
  thumbnail_url text not null default '',
  preview_video_url text not null default '',
  xml_file_url text not null default '',
  xml_file_name text not null default '',
  alight_motion_url text not null default '',
  is_featured boolean not null default false,
  is_trending boolean not null default false,
  is_published boolean not null default true,
  download_count bigint not null default 0 check (download_count >= 0),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_projects_published_created
  on public.projects (is_published, created_at desc);
create index if not exists idx_projects_category
  on public.projects (category_slug);

create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

drop trigger if exists trg_projects_updated_at on public.projects;
create trigger trg_projects_updated_at
  before update on public.projects
  for each row execute function public.set_updated_at();

-- 4. Favourites table (viewer device key synced without forcing login)
create table if not exists public.favourites (
  id uuid primary key default gen_random_uuid(),
  device_key text not null check (char_length(device_key) between 8 and 128),
  project_id uuid not null references public.projects(id) on delete cascade,
  created_at timestamptz not null default now(),
  unique (device_key, project_id)
);

create index if not exists idx_favourites_device
  on public.favourites (device_key);

-- 5. Download statistics events table
create table if not exists public.download_events (
  id uuid primary key default gen_random_uuid(),
  project_id uuid not null references public.projects(id) on delete cascade,
  download_type text not null check (download_type in ('xml', 'alight_motion')),
  created_at timestamptz not null default now()
);

create index if not exists idx_download_events_project
  on public.download_events (project_id, created_at desc);

-- 6. Atomic download counter RPC (safe for public callers)
create or replace function public.record_download(
  p_project_id uuid,
  p_download_type text
)
returns bigint
language plpgsql
security definer
set search_path = public
as $$
declare
  v_count bigint;
begin
  if p_download_type not in ('xml', 'alight_motion') then
    raise exception 'Invalid download type';
  end if;

  if not exists (
    select 1 from public.projects
    where id = p_project_id and is_published = true
  ) then
    raise exception 'Project not found or not published';
  end if;

  insert into public.download_events (project_id, download_type)
  values (p_project_id, p_download_type);

  update public.projects
  set download_count = download_count + 1
  where id = p_project_id
  returning download_count into v_count;

  return coalesce(v_count, 0);
end;
$$;

grant execute on function public.record_download(uuid, text) to anon, authenticated;

-- 7. Row Level Security (RLS)
alter table public.categories enable row level security;
alter table public.projects enable row level security;
alter table public.favourites enable row level security;
alter table public.download_events enable row level security;

-- Categories: everyone reads, only admin writes
drop policy if exists "categories_public_read" on public.categories;
create policy "categories_public_read"
  on public.categories for select
  using (true);

drop policy if exists "categories_admin_write" on public.categories;
create policy "categories_admin_write"
  on public.categories for all
  to authenticated
  using (public.is_majedify_admin())
  with check (public.is_majedify_admin());

-- Projects: public reads published; admin reads/writes everything
drop policy if exists "projects_public_read" on public.projects;
create policy "projects_public_read"
  on public.projects for select
  using (is_published = true or public.is_majedify_admin());

drop policy if exists "projects_admin_insert" on public.projects;
create policy "projects_admin_insert"
  on public.projects for insert
  to authenticated
  with check (public.is_majedify_admin());

drop policy if exists "projects_admin_update" on public.projects;
create policy "projects_admin_update"
  on public.projects for update
  to authenticated
  using (public.is_majedify_admin())
  with check (public.is_majedify_admin());

drop policy if exists "projects_admin_delete" on public.projects;
create policy "projects_admin_delete"
  on public.projects for delete
  to authenticated
  using (public.is_majedify_admin());

-- Favourites: public viewers can read/insert/delete their device_key entries
drop policy if exists "favourites_public_select" on public.favourites;
create policy "favourites_public_select"
  on public.favourites for select
  using (true);

drop policy if exists "favourites_public_insert" on public.favourites;
create policy "favourites_public_insert"
  on public.favourites for insert
  with check (char_length(device_key) between 8 and 128);

drop policy if exists "favourites_public_delete" on public.favourites;
create policy "favourites_public_delete"
  on public.favourites for delete
  using (char_length(device_key) between 8 and 128);

-- Download events: only admin reads analytics directly (writes go through RPC)
drop policy if exists "download_events_admin_read" on public.download_events;
create policy "download_events_admin_read"
  on public.download_events for select
  to authenticated
  using (public.is_majedify_admin());

-- 8. Storage buckets for XML files, thumbnails, and preview videos
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values
  (
    'majedify-xml',
    'majedify-xml',
    true,
    10485760, -- 10 MB max per XML preset
    array['application/xml', 'text/xml', 'application/octet-stream']
  ),
  (
    'majedify-media',
    'majedify-media',
    true,
    52428800, -- 50 MB max per thumbnail / preview video
    array['image/jpeg', 'image/png', 'image/webp', 'video/mp4', 'video/webm', 'video/quicktime']
  )
on conflict (id) do update set
  public = excluded.public,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;

-- Storage RLS: public read, admin-only upload/update/delete
drop policy if exists "storage_public_read" on storage.objects;
create policy "storage_public_read"
  on storage.objects for select
  using (bucket_id in ('majedify-xml', 'majedify-media'));

drop policy if exists "storage_admin_insert" on storage.objects;
create policy "storage_admin_insert"
  on storage.objects for insert
  to authenticated
  with check (
    bucket_id in ('majedify-xml', 'majedify-media')
    and public.is_majedify_admin()
  );

drop policy if exists "storage_admin_update" on storage.objects;
create policy "storage_admin_update"
  on storage.objects for update
  to authenticated
  using (
    bucket_id in ('majedify-xml', 'majedify-media')
    and public.is_majedify_admin()
  )
  with check (
    bucket_id in ('majedify-xml', 'majedify-media')
    and public.is_majedify_admin()
  );

drop policy if exists "storage_admin_delete" on storage.objects;
create policy "storage_admin_delete"
  on storage.objects for delete
  to authenticated
  using (
    bucket_id in ('majedify-xml', 'majedify-media')
    and public.is_majedify_admin()
  );
