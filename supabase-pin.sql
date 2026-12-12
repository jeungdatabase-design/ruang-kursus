-- Fitur Siswa Ganti PIN Sendiri. Jalankan SETELAH supabase-setup.sql, di SQL Editor Supabase. Aman diulang.
create or replace function public.rk_ganti_pin(p_token text, p_lama text, p_baru text) returns void
language plpgsql security definer set search_path=public,extensions as $$
declare
  s rk_sesi;
  v_data jsonb;
  v_hp_digits text;
  v_pin_lama text;
begin
  s := rk_cek(p_token);
  if s.role <> 'siswa' or coalesce(s.uid, '') = '' then
    raise exception 'Hanya siswa yang dapat mengganti PIN lewat menu ini';
  end if;
  if coalesce(trim(p_baru), '') !~ '^[0-9]{4,6}$' then
    raise exception 'PIN baru harus 4 sampai 6 digit angka';
  end if;

  select data into v_data from rk_data where kind = 's' and id = s.uid;
  if v_data is null then
    raise exception 'Data siswa tidak ditemukan';
  end if;

  v_hp_digits := regexp_replace(coalesce(v_data->>'hp', ''), '\D', '', 'g');
  v_pin_lama := coalesce(
    nullif(trim(v_data->>'pin'), ''),
    case when length(v_hp_digits) >= 4 then right(v_hp_digits, 4) else '1234' end
  );

  if trim(coalesce(p_lama, '')) <> v_pin_lama then
    raise exception 'PIN lama tidak sesuai';
  end if;
  if trim(p_baru) = v_pin_lama then
    raise exception 'PIN baru harus berbeda dari PIN lama';
  end if;

  update rk_data
  set data = jsonb_set(data, '{pin}', to_jsonb(trim(p_baru)), true)
  where kind = 's' and id = s.uid;
end $$;

revoke all on function public.rk_ganti_pin(text, text, text) from public;
grant execute on function public.rk_ganti_pin(text, text, text) to anon, authenticated;
