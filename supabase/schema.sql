-- Cinethos bulut veri şeması (Supabase / PostgreSQL)
--
-- Bu dosya kaynak kod deposunda tutulur; gizli anahtar içermez. Yeni bir
-- Supabase projesinde SQL editöründe veya `supabase db push` ile uygulanır.
-- Mevcut projeler için supabase/migrations/ altındaki migration'ı çalıştırın.
--
-- Tasarım:
--  * Birincil anahtar (user_id, id)'dir. `id` tek başına global değildir;
--    böylece iki farklı hesap aynı yerel profil kimliğini kullansa bile
--    satırları çakışmaz ve RLS izolasyonu bozulmaz.
--  * `id` deterministiktir: `<profileId>:<kind>:<key>`. Aynı kayıt tekrar
--    gönderildiğinde `on_conflict=user_id,id` ile ikinci satır oluşmaz.
--  * Silme tombstone ile yapılır (`deleted_at`); payload silinmiş kayıtta
--    null olabilir ve başka cihazda veriyi geri getirmez.
--  * Satır düzeyi güvenlik (RLS): kullanıcı yalnızca `auth.uid()` satırlarını
--    görür, ekler, günceller ve siler. Anon rolünün hiçbir erişimi yoktur.
--  * Profil-hesap eşlemesi `kind='profile', record_key='preferences'` satırı
--    ve istemcideki kullanıcı bazlı bağlantı haritasıyla temsil edilir.

create table if not exists public.cloud_records (
  user_id uuid not null references auth.users (id) on delete cascade,
  id text not null,
  profile_id text not null,
  kind text not null check (kind in ('profile', 'item')),
  record_key text not null,
  revision integer not null default 1 check (revision > 0),
  updated_at timestamptz not null default now(),
  deleted_at timestamptz,
  device_id text not null default 'unknown',
  payload jsonb,
  primary key (user_id, id),
  constraint cloud_records_id_format check (id = profile_id || ':' || kind || ':' || record_key),
  constraint cloud_records_profile_format check (profile_id ~ '^[A-Za-z0-9_-]{1,100}$'),
  constraint cloud_records_key_format check (
    (kind = 'profile' and record_key = 'preferences')
    or (kind = 'item' and record_key ~ '^(movie|tv):[^[:space:]:]{1,180}$')
  ),
  constraint cloud_records_device_length check (char_length(device_id) between 1 and 100),
  constraint cloud_records_payload_size check (payload is null or pg_column_size(payload) <= 1000000),
  constraint cloud_records_tombstone_payload check (deleted_at is null or payload is null)
);

create index if not exists cloud_records_user_id_idx
  on public.cloud_records (user_id);

create index if not exists cloud_records_user_profile_idx
  on public.cloud_records (user_id, profile_id);

create index if not exists cloud_records_user_updated_idx
  on public.cloud_records (user_id, updated_at);

alter table public.cloud_records enable row level security;
-- Tablo sahibi (postgres) dışında hiç kimse RLS'i atlayamaz.
alter table public.cloud_records force row level security;

revoke all on public.cloud_records from public;
revoke all on public.cloud_records from anon;
grant select, insert, update, delete on public.cloud_records to authenticated;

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
