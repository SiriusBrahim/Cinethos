-- N-06 hesap izolasyonu migration'ı.
-- Eski şemada cloud_records.id tek başına primary key idi. Aynı yerel profil
-- kimliği iki hesapta kullanılırsa ikinci hesabın yazımı birinci hesabın
-- satırıyla çakışabiliyordu. Birincil anahtar (user_id, id) yapılır.
--
-- Bu migration veri silmez: mevcut satırların user_id ve id değerleri korunur.
-- Supabase SQL editöründe bir kez çalıştırın; ardından şema doğrulamasını
-- docs/ANDROID_N06_CLOUD_FOUNDATION.md içindeki sorgularla kontrol edin.

begin;

alter table public.cloud_records drop constraint if exists cloud_records_pkey;
alter table public.cloud_records
  add constraint cloud_records_pkey primary key (user_id, id);

do $$
begin
  if not exists (select 1 from pg_constraint where conname = 'cloud_records_id_format') then
    alter table public.cloud_records
      add constraint cloud_records_id_format
      check (id = profile_id || ':' || kind || ':' || record_key);
  end if;
  if not exists (select 1 from pg_constraint where conname = 'cloud_records_profile_format') then
    alter table public.cloud_records
      add constraint cloud_records_profile_format
      check (profile_id ~ '^[A-Za-z0-9_-]{1,100}$');
  end if;
  if not exists (select 1 from pg_constraint where conname = 'cloud_records_key_format') then
    alter table public.cloud_records
      add constraint cloud_records_key_format
      check (
        (kind = 'profile' and record_key = 'preferences')
        or (kind = 'item' and record_key ~ '^(movie|tv):[^[:space:]:]{1,180}$')
      );
  end if;
  if not exists (select 1 from pg_constraint where conname = 'cloud_records_device_length') then
    alter table public.cloud_records
      add constraint cloud_records_device_length
      check (char_length(device_id) between 1 and 100);
  end if;
  if not exists (select 1 from pg_constraint where conname = 'cloud_records_payload_size') then
    alter table public.cloud_records
      add constraint cloud_records_payload_size
      check (payload is null or pg_column_size(payload) <= 1000000);
  end if;
  if not exists (select 1 from pg_constraint where conname = 'cloud_records_tombstone_payload') then
    alter table public.cloud_records
      add constraint cloud_records_tombstone_payload
      check (deleted_at is null or payload is null);
  end if;
end $$;

create index if not exists cloud_records_user_updated_idx
  on public.cloud_records (user_id, updated_at);

alter table public.cloud_records enable row level security;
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

commit;
