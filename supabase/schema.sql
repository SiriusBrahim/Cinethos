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

-- İyimser eşzamanlılıkla toplu kayıt yazımı. İstemci her kayıt için
-- beklediği sunucu sürümünü (`expected_revision`, yeni kayıtta 0) gönderir.
-- Satır `FOR UPDATE` ile kilitlenir; sürüm uyuşmazsa yazım reddedilir ve
-- mevcut sunucu satırı `conflicts` içinde döndürülür. Kullanıcı kimliği
-- yalnızca auth.uid() değeridir. SECURITY INVOKER olarak RLS korunur.
create or replace function public.push_cloud_records(p_records jsonb)
returns jsonb
language plpgsql
security invoker
set search_path = public, pg_temp
as $$
declare
  uid uuid := auth.uid();
  item jsonb;
  existing public.cloud_records%rowtype;
  accepted jsonb := '[]'::jsonb;
  conflicts jsonb := '[]'::jsonb;
  v_rows jsonb := coalesce(p_records, '[]'::jsonb);
  v_id text;
  v_profile_id text;
  v_kind text;
  v_record_key text;
  v_revision integer;
  v_expected_revision integer;
  v_updated_at timestamptz;
  v_deleted_at timestamptz;
  v_device_id text;
  v_payload jsonb;
begin
  if uid is null then
    raise exception 'not_authenticated' using errcode = '28000';
  end if;
  if jsonb_typeof(v_rows) <> 'array' then
    raise exception 'invalid_records' using errcode = '22023';
  end if;
  if jsonb_array_length(v_rows) > 200 then
    raise exception 'too_many_records' using errcode = '22023';
  end if;

  for item in
    select t.value
      from jsonb_array_elements(v_rows) with ordinality as t(value, ord)
     order by t.value->>'id', ord
  loop
    v_id := item->>'id';
    v_profile_id := item->>'profile_id';
    v_kind := item->>'kind';
    v_record_key := item->>'record_key';
    v_revision := nullif(item->>'revision', '')::integer;
    v_expected_revision := coalesce(nullif(item->>'expected_revision', '')::integer, -1);
    v_updated_at := nullif(item->>'updated_at', '')::timestamptz;
    v_deleted_at := nullif(item->>'deleted_at', '')::timestamptz;
    v_device_id := coalesce(nullif(item->>'device_id', ''), 'unknown');
    v_payload := case
      when item->'payload' is null or item->'payload' = 'null'::jsonb then null
      else item->'payload'
    end;

    if v_id is null or v_profile_id is null or v_record_key is null
       or v_kind not in ('profile', 'item') then
      raise exception 'invalid_record' using errcode = '22023';
    end if;
    if v_expected_revision < 0 or v_expected_revision > 2147483646 then
      raise exception 'invalid_expected_revision' using errcode = '22023';
    end if;

    select * into existing
      from public.cloud_records
     where user_id = uid and id = v_id
       for update;

    if not found then
      if v_expected_revision <> 0 then
        raise exception 'cloud_record_missing' using errcode = 'P0002';
      end if;
      if v_revision is null or v_revision < 1 then
        raise exception 'invalid_revision' using errcode = '22023';
      end if;
      insert into public.cloud_records (
        user_id, id, profile_id, kind, record_key, revision,
        updated_at, deleted_at, device_id, payload
      ) values (
        uid, v_id, v_profile_id, v_kind, v_record_key, v_revision,
        coalesce(v_updated_at, now()), v_deleted_at, v_device_id, v_payload
      );
      accepted := accepted || to_jsonb(v_id);
      continue;
    end if;

    if existing.revision = v_revision
       and existing.profile_id = v_profile_id
       and existing.kind = v_kind
       and existing.record_key = v_record_key
       and existing.device_id = v_device_id
       and existing.deleted_at is not distinct from v_deleted_at
       and existing.payload is not distinct from v_payload
       and (v_expected_revision = existing.revision - 1 or v_expected_revision = existing.revision) then
      accepted := accepted || to_jsonb(v_id);
      continue;
    end if;

    if v_expected_revision <> existing.revision then
      conflicts := conflicts || jsonb_build_object(
        'id', v_id,
        'reason', 'revision-mismatch',
        'remote', to_jsonb(existing)
      );
      continue;
    end if;

    if v_revision is null or v_revision <= existing.revision then
      raise exception 'revision_regression' using errcode = '22023';
    end if;

    update public.cloud_records
       set profile_id = v_profile_id,
           kind = v_kind,
           record_key = v_record_key,
           revision = greatest(existing.revision + 1, v_revision),
           updated_at = coalesce(v_updated_at, now()),
           deleted_at = v_deleted_at,
           device_id = v_device_id,
           payload = v_payload
     where user_id = uid and id = v_id;
    accepted := accepted || to_jsonb(v_id);
  end loop;

  return jsonb_build_object('accepted', accepted, 'conflicts', conflicts);
end;
$$;

revoke all on function public.push_cloud_records(jsonb) from public;
revoke all on function public.push_cloud_records(jsonb) from anon;
grant execute on function public.push_cloud_records(jsonb) to authenticated;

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
