-- N-06 iyimser eşzamanlılık RPC'si.
-- Eski istemci `on_conflict=user_id,id` + `merge-duplicates` ile koşulsuz
-- upsert yapıyordu; iki cihaz aynı eski sürümü okuyup yazınca ikinci yazım
-- birinciyi sessizce eziyordu. Bu migration yalnızca yeni bir fonksiyon ve
-- yetki tanımlar; mevcut tablo satırlarına dokunmaz, veri silmez veya
-- yeniden oluşturmaz. Eski şema üzerinde güvenle uygulanabilir.
--
-- Sözleşme:
--  * Kullanıcı kimliği daima auth.uid() değeridir; istemciden user_id alınmaz.
--  * Satır `SELECT ... FOR UPDATE` ile kilitlenir, karşılaştırma ve yazma aynı
--    transaction içinde atomiktir.
--  * İstemcinin beklediği sürüm (expected_revision) mevcut sunucu sürümüyle
--    eşleşmezse yazım reddedilir ve mevcut satır `conflicts` içinde döner.
--  * Aynı hedef sürüm ve aynı içerikle tekrar gelen yazım idempotent kabul edilir.
--  * Sürüm geriye düşürülemez; güncellemede revision > mevcut revision şarttır.
--  * Fonksiyon SECURITY INVOKER çalışır; RLS politikaları korunur.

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

  -- Aynı batch içindeki kayıtlar kimliğe göre sıralanır; iki eşzamanlı
  -- isteğin satır kilitlerini farklı sırada alıp kilitlenmesini önler.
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

    -- Idempotent tekrar: ilk yazım tamamlandıktan sonra aynı hedef sürüm ve
    -- aynı içerikle gelen istek yeni bir sürüm üretmeden başarılı sayılır.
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
