-- Aşama 7 — Cinethos bulut veri şeması (Supabase / PostgreSQL)
--
-- Bu dosya KAYNAK KOD deposunda tutulur; gizli anahtar içermez. Uygulamak için
-- Supabase SQL editöründe çalıştırın (veya `supabase db push`).
--
-- Tasarım:
--  * Her satır tek bir kayıt (profil tercihleri veya tek bir yapım) taşır.
--  * `id` deterministiktir (`<profileId>:<kind>:<key>`), bu yüzden aynı kayıt
--    iki cihazdan gönderildiğinde ikinci satır oluşmaz (idempotent yazma).
--  * Silme "tombstone" ile yapılır (`deleted_at`), böylece silinen kayıt başka
--    cihazda yeniden görünmez.
--  * Satır düzeyi güvenlik (RLS): kullanıcı yalnızca `auth.uid()` satırlarını
--    görür ve yazabilir. Sunucu tarafı kontrol; istemciye güvenilmez.

create table if not exists public.cloud_records (
  id text primary key,
  user_id uuid not null references auth.users (id) on delete cascade,
  profile_id text not null,
  kind text not null check (kind in ('profile', 'item')),
  record_key text not null,
  revision integer not null default 1 check (revision > 0),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz,
  device_id text not null default 'unknown',
  payload jsonb
);

create index if not exists cloud_records_user_id_idx
  on public.cloud_records (user_id);

create index if not exists cloud_records_user_profile_idx
  on public.cloud_records (user_id, profile_id);

alter table public.cloud_records enable row level security;
-- Tablo sahibi (postgres) dışında hiç kimse RLS'i atlayamaz.
alter table public.cloud_records force row level security;

drop policy if exists cloud_records_select_own on public.cloud_records;
create policy cloud_records_select_own
  on public.cloud_records
  for select
  to authenticated
  using ((select auth.uid()) = user_id);

drop policy if exists cloud_records_insert_own on public.cloud_records;
create policy cloud_records_insert_own
  on public.cloud_records
  for insert
  to authenticated
  with check ((select auth.uid()) = user_id);

drop policy if exists cloud_records_update_own on public.cloud_records;
create policy cloud_records_update_own
  on public.cloud_records
  for update
  to authenticated
  using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);

drop policy if exists cloud_records_delete_own on public.cloud_records;
create policy cloud_records_delete_own
  on public.cloud_records
  for delete
  to authenticated
  using ((select auth.uid()) = user_id);

-- Anonim rolü hiçbir satıra erişemez (paylaşılan/genel veri yoktur).
revoke all on public.cloud_records from anon;

-- Kullanıcının kendi verisini dışa aktarması (veri taşınabilirliği hakkı).
create or replace function public.export_my_data()
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
  uid uuid := auth.uid();
  result jsonb;
begin
  if uid is null then
    raise exception 'not_authenticated' using errcode = '28000';
  end if;
  select coalesce(jsonb_agg(to_jsonb(r) order by r.id), '[]'::jsonb)
    into result
    from public.cloud_records r
   where r.user_id = uid;
  return result;
end;
$$;

revoke all on function public.export_my_data() from public, anon;
grant execute on function public.export_my_data() to authenticated;

-- Hesap ve bulut verisi silme (kullanıcı talebi). Kayıtlar önce silinir,
-- ardından kimlik doğrulama kaydı; cascade zaten veriyi temizler.
create or replace function public.delete_my_account()
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  uid uuid := auth.uid();
begin
  if uid is null then
    raise exception 'not_authenticated' using errcode = '28000';
  end if;
  delete from public.cloud_records where user_id = uid;
  delete from auth.users where id = uid;
end;
$$;

revoke all on function public.delete_my_account() from public, anon;
grant execute on function public.delete_my_account() to authenticated;
