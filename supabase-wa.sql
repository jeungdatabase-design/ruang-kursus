-- Notifikasi WhatsApp (Fonnte). Jalankan SETELAH supabase-setup.sql, di SQL Editor. Aman diulang.
create extension if not exists pg_cron;
create extension if not exists pg_net;

create table if not exists public.rk_wa(id int primary key check(id=1), cfg jsonb not null);
create table if not exists public.rk_wa_log(
  kunci text primary key, waktu timestamptz not null default now(), tgl date not null,
  nama text, peran text, req bigint, ok boolean, ket text);
alter table public.rk_wa enable row level security;
alter table public.rk_wa_log enable row level security;
revoke all on public.rk_wa, public.rk_wa_log from anon, authenticated;

insert into public.rk_wa values(1, jsonb_build_object(
 'aktif',false,'token','','jam','07:00','zona','Asia/Jakarta','keSiswa',true,'keIns',true,'ins','{}'::jsonb,
 'pSiswa',E'Assalamu’alaikum {nama} 👋\n\nHari ini ada jadwal *{kelas}*\n🗓 {tanggal}\n⏰ {jam}\n📘 {topik}\n📍 {ruang}\n\nSampai jumpa di kelas!',
 'pIns',E'Assalamu’alaikum {nama} 👋\n\nPengingat mengajar hari ini:\n*{kelas}*\n🗓 {tanggal}\n⏰ {jam}\n📘 {topik}\n📍 {ruang}',
 'tagAktif',false,'lunasAktif',false,'tagHari',7,
 'pTagih',E'Assalamu’alaikum {nama} 😊\n\nSemoga Anda sehat dan semangat belajar.\n\nSekadar mengingatkan dengan hormat, biaya kursus *{kelas}* ({semester}) masih tersisa *{sisa}*.\nSudah dibayar: {dibayar} dari {total}.\n\nSilakan dibayar saat sudah ada kelapangan. Jika sudah membayar, mohon abaikan pesan ini.\n\nTerima kasih, semoga rezekinya selalu dilancarkan 🙏',
 'pLunas',E'Assalamu’alaikum {nama} 🌟\n\nAlhamdulillah, pembayaran kursus *{kelas}* ({semester}) sebesar *{total}* sudah *LUNAS*.\n\nTerima kasih atas kepercayaannya. Semoga ilmunya berkah dan bermanfaat. Tetap semangat belajar! 🙏',
 'welcomeAuto',true,'appLink','',
 'pDaftar',E'Halo {nama}, Anda telah terdaftar di Ruang Kursus ({kelas}).\n\nSilakan unduh aplikasi di:\n{link}\n\nInformasi Login Siswa:\n• Username: {username}\n• PIN: {pin}'
)) on conflict(id) do nothing;

-- Tambahkan kolom pengaturan baru tanpa menimpa pengaturan lama yang sudah ada.
update public.rk_wa set cfg = jsonb_build_object(
 'tagAktif',false,'lunasAktif',false,'tagHari',7,
 'pTagih',E'Assalamu’alaikum {nama} 😊\n\nSemoga Anda sehat dan semangat belajar.\n\nSekadar mengingatkan dengan hormat, biaya kursus *{kelas}* ({semester}) masih tersisa *{sisa}*.\nSudah dibayar: {dibayar} dari {total}.\n\nSilakan dibayar saat sudah ada kelapangan. Jika sudah membayar, mohon abaikan pesan ini.\n\nTerima kasih, semoga rezekinya selalu dilancarkan 🙏',
 'pLunas',E'Assalamu’alaikum {nama} 🌟\n\nAlhamdulillah, pembayaran kursus *{kelas}* ({semester}) sebesar *{total}* sudah *LUNAS*.\n\nTerima kasih atas kepercayaannya. Semoga ilmunya berkah dan bermanfaat. Tetap semangat belajar! 🙏',
 'welcomeAuto',true,'appLink','',
 'pDaftar',E'Halo {nama}, Anda telah terdaftar di Ruang Kursus ({kelas}).\n\nSilakan unduh aplikasi di:\n{link}\n\nInformasi Login Siswa:\n• Username: {username}\n• PIN: {pin}'
) || cfg where id=1;

-- Kirim satu pesan, sekali saja per kunci.
create or replace function public.rk_wa_antre(p_kunci text, p_tgl date, p_nama text, p_peran text, p_nomor text, p_pesan text, p_token text)
returns int language plpgsql security definer set search_path=public,extensions as $$
declare v_no text := regexp_replace(coalesce(p_nomor,''),'\D','','g'); v_req bigint;
begin
  if length(v_no)<8 then return 0; end if;
  insert into rk_wa_log(kunci,tgl,nama,peran) values(p_kunci,p_tgl,p_nama,p_peran) on conflict do nothing;
  if not found then return 0; end if;
  select net.http_post(url:='https://api.fonnte.com/send',
    body:=jsonb_build_object('target',v_no,'message',p_pesan,'countryCode','62'),
    headers:=jsonb_build_object('Authorization',p_token,'Content-Type','application/json'),
    timeout_milliseconds:=10000) into v_req;
  update rk_wa_log set req=v_req where kunci=p_kunci;
  return 1;
end $$;

create or replace function public.rk_wa_hasil() returns void
language sql security definer set search_path=public,extensions as $$
  update rk_wa_log l set
    ok = coalesce(r.content ~* '"status"\s*:\s*true', false),
    ket = coalesce(
      nullif(substring(r.content from '"reason"\s*:\s*"([^"]*)"'), ''),
      nullif(r.error_msg, ''),
      case when r.status_code >= 400 then 'HTTP '||r.status_code end
    )
  from net._http_response r where r.id=l.req and l.ok is null
$$;

create or replace function public.rk_wa_isi(p_pola text, p jsonb) returns text
language plpgsql immutable as $$
declare k text; v text; hasil text := coalesce(p_pola,'');
begin
  for k,v in select * from jsonb_each_text(p) loop hasil := replace(hasil,'{'||k||'}',coalesce(v,'-')); end loop;
  return hasil;
end $$;

create or replace function public.rk_wa_proses(p_paksa boolean) returns int
language plpgsql security definer set search_path=public,extensions as $$
declare c jsonb; skr timestamp; v_tgl date; v_hari text; v_jam text; v_js text; v_topik text;
  m record; s record; v_ins_rec record; v_ins_names text[]; v_ins_key text;
  v_idx int; v_n int; v_l int; v_g int; v_gn int; v_dur int; v_data jsonb; v_total int := 0;
begin
  select cfg into c from rk_wa where id=1;
  if coalesce(c->>'token','')='' then return 0; end if;
  skr := now() at time zone coalesce(c->>'zona','Asia/Jakarta');
  v_tgl := skr::date;
  v_hari := (array['Minggu','Senin','Selasa','Rabu','Kamis','Jumat','Sabtu'])[extract(dow from v_tgl)::int+1]
    ||', '||extract(day from v_tgl)::int||' '
    ||(array['Januari','Februari','Maret','April','Mei','Juni','Juli','Agustus','September','Oktober','November','Desember'])[extract(month from v_tgl)::int]
    ||' '||extract(year from v_tgl)::int;
  for m in
    select j.id, j.data d, k.id kid, k.data kd from rk_data j
    join rk_data k on k.kind='k' and k.id=j.data->>'k'
    where j.kind='j' and j.data->>'tgl'=to_char(v_tgl,'YYYY-MM-DD')
      and coalesce(j.data->>'st','')<>'batal' and coalesce(k.data->>'aktif','true')<>'false'
  loop
    v_jam := coalesce(nullif(m.d->>'jam',''),'09:00');
    select count(*) into v_idx from rk_data x where x.kind='j' and x.data->>'k'=m.kid
      and x.data->>'sem'=m.d->>'sem' and coalesce(x.data->>'st','')<>'batal'
      and (x.data->>'tgl')||(x.data->>'jam') < (m.d->>'tgl')||(m.d->>'jam');
    v_topik := coalesce(nullif(m.d->>'topik',''),
      (select data->>'judul' from rk_data where kind='m' and id=m.d->>'mod' and data->>'k'=m.kid),
      (select data->>'judul' from rk_data where kind='m' and data->>'k'=m.kid order by pos,id offset v_idx limit 1),
      'Pertemuan '||(v_idx+1));
    v_data := jsonb_build_object('kelas',m.kd->>'nama','tanggal',v_hari,'jam',v_jam,'topik',v_topik,
      'ruang',coalesce(nullif(m.d->>'ruang',''),'-'),'instruktur',coalesce(nullif(m.kd->>'ins',''),'Instruktur'));

    -- Mendukung banyak instruktur & banyak nomor WA per kelas (dipisah koma)
    if coalesce((c->>'keIns')::boolean,true) and (p_paksa or v_jam>to_char(skr,'HH24:MI')) then
      v_ins_names := regexp_split_to_array(coalesce(m.kd->>'ins',''), '[,;\n]+');
      for v_ins_rec in
        select
          p.idx,
          trim(p.no) as no,
          coalesce(nullif(trim(v_ins_names[p.idx]), ''), v_data->>'instruktur') as ins_nama
        from unnest(string_to_array(coalesce(c->'ins'->>m.kid,''), ',')) with ordinality as p(no, idx)
      loop
        v_ins_key := case when v_ins_rec.idx = 1 then m.id||'|'||v_tgl||'|ins' else m.id||'|'||v_tgl||'|ins|'||v_ins_rec.idx end;
        v_total := v_total + rk_wa_antre(
          v_ins_key,
          v_tgl,
          v_ins_rec.ins_nama,
          'Instruktur',
          v_ins_rec.no,
          rk_wa_isi(c->>'pIns', v_data||jsonb_build_object('nama',v_ins_rec.ins_nama)),
          c->>'token'
        );
      end loop;
    end if;

    if not coalesce((c->>'keSiswa')::boolean,true) then continue; end if;
    -- giliran laptop, sama seperti di aplikasi
    v_l := coalesce(nullif(m.kd->>'laptop','')::numeric,0)::int;
    v_dur := greatest(15, coalesce(nullif(m.kd->>'durasi','')::numeric,90))::int;
    select count(*) into v_n from rk_data where kind='s' and data->>'kelas'=m.kid;
    for s in select id, data, (row_number() over(order by pos,id)-1)::int i from rk_data where kind='s' and data->>'kelas'=m.kid loop
      v_js := v_jam;
      if v_l>0 and v_n>v_l then
        v_g := s.i / v_l; v_gn := ceil(v_n::numeric / v_l)::int;
        if m.kd->>'mode'='gilir' and v_idx % v_gn <> v_g then continue; end if;
        if coalesce(m.kd->>'mode','sesi')='sesi' then v_js := to_char(v_jam::time + make_interval(mins=>v_g*v_dur),'HH24:MI'); end if;
      end if;
      if p_paksa or v_js>to_char(skr,'HH24:MI') then
        v_total := v_total + rk_wa_antre(m.id||'|'||v_tgl||'|'||s.id, v_tgl, s.data->>'nama', 'Siswa', s.data->>'hp',
          rk_wa_isi(c->>'pSiswa', v_data||jsonb_build_object('nama',s.data->>'nama','jam',v_js)), c->>'token');
      end if;
    end loop;
  end loop;
  return v_total;
end $$;

create or replace function public.rk_wa_tagihan(p_paksa boolean) returns int
language plpgsql security definer set search_path=public,extensions as $$
declare c jsonb; v_tgl date; v_sem text; v_nsem text; s record; v_total numeric; v_bayar numeric; v_sisa numeric;
  v_data jsonb; v_hari int; v_n int := 0;
begin
  select cfg into c from rk_wa where id=1;
  if coalesce(c->>'token','')='' then return 0; end if;
  v_tgl := (now() at time zone coalesce(c->>'zona','Asia/Jakarta'))::date;
  v_hari := greatest(1, coalesce((c->>'tagHari')::int,7));
  select data#>>'{}' into v_sem from rk_data where kind='meta' and id='cur';
  select data->>'nama' into v_nsem from rk_data where kind='sem' and id=v_sem;
  for s in
    select a.id, a.data d, k.data kd from rk_data a
    join rk_data k on k.kind='k' and k.id=a.data->>'kelas' where a.kind='s'
  loop
    v_total := greatest(0, coalesce(nullif(s.kd->>'biaya','')::numeric,0) - coalesce(nullif(s.d->>'diskon','')::numeric,0));
    if v_total=0 then continue; end if;
    select coalesce(sum((data->>'jumlah')::numeric),0) into v_bayar from rk_data
      where kind='p' and data->>'siswa'=s.id and data->>'sem'=v_sem;
    v_sisa := greatest(0, v_total-v_bayar);
    v_data := jsonb_build_object('nama',s.d->>'nama','kelas',s.kd->>'nama','semester',coalesce(v_nsem,'-'),
      'total','Rp '||replace(to_char(v_total,'FM999,999,999,990'),',','.'),
      'dibayar','Rp '||replace(to_char(v_bayar,'FM999,999,999,990'),',','.'),
      'sisa','Rp '||replace(to_char(v_sisa,'FM999,999,999,990'),',','.'));
    if v_sisa=0 then
      -- Ucapan lunas: hanya sekali per siswa per semester.
      if coalesce((c->>'lunasAktif')::boolean,false) then
        v_n := v_n + rk_wa_antre('lunas|'||v_sem||'|'||s.id, v_tgl, s.d->>'nama', 'Ucapan lunas', s.d->>'hp',
          rk_wa_isi(c->>'pLunas',v_data), c->>'token');
      end if;
    elsif coalesce((c->>'tagAktif')::boolean,false)
      -- jangan ditagih kalau konfirmasi transfernya sedang diperiksa
      and not exists(select 1 from rk_data where kind='kf' and data->>'siswa'=s.id and data->>'sem'=v_sem and data->>'st'='menunggu')
      and (p_paksa or not exists(select 1 from rk_wa_log where kunci like 'tag|'||v_sem||'|'||s.id||'|%'
             and ok is distinct from false and tgl > v_tgl - v_hari))
    then
      v_n := v_n + rk_wa_antre('tag|'||v_sem||'|'||s.id||'|'||v_tgl, v_tgl, s.d->>'nama', 'Pengingat tagihan', s.d->>'hp',
        rk_wa_isi(c->>'pTagih',v_data), c->>'token');
    end if;
  end loop;
  return v_n;
end $$;

create or replace function public.rk_wa_cron() returns void
language plpgsql security definer set search_path=public,extensions as $$
declare c jsonb; v_jam text; v_tgl date;
begin
  perform rk_wa_hasil();
  select cfg into c from rk_wa where id=1;
  v_tgl := (now() at time zone coalesce(c->>'zona','Asia/Jakarta'))::date;
  -- catatan lunas disimpan agar tidak terkirim ulang; yang gagal dicoba lagi besoknya
  delete from rk_wa_log where (tgl < v_tgl - 40 and kunci not like 'lunas|%')
    or (kunci like 'lunas|%' and ok=false and tgl < v_tgl);
  v_jam := to_char(now() at time zone coalesce(c->>'zona','Asia/Jakarta'),'HH24:MI');
  if coalesce((c->>'aktif')::boolean,false) and v_jam >= c->>'jam' then
    perform rk_wa_proses(false);
  end if;
  -- tagihan hanya dikirim mulai jam kirim sampai pukul 20:00
  if v_jam >= c->>'jam' and v_jam < '20:00' then
    perform rk_wa_tagihan(false);
  end if;
end $$;

-- Fungsi untuk aplikasi (khusus admin)
create or replace function public.rk_wa_cek(p_token text) returns void
language plpgsql security definer set search_path=public,extensions as $$
declare s rk_sesi;
begin
  s := rk_cek(p_token);
  if s.role<>'admin' then raise exception 'Tidak diizinkan'; end if;
end $$;

create or replace function public.rk_wa_muat(p_token text) returns jsonb
language plpgsql security definer set search_path=public,extensions as $$
declare v_cfg jsonb; v_log jsonb;
begin
  perform rk_wa_cek(p_token); perform rk_wa_hasil();
  select (cfg - 'token') || jsonb_build_object('adaToken', coalesce(cfg->>'token','')<>'') into v_cfg from rk_wa where id=1;
  select coalesce(jsonb_agg(to_jsonb(x) order by x.waktu desc),'[]') into v_log
    from (select waktu,nama,peran,ok,ket from rk_wa_log order by waktu desc limit 20) x;
  return jsonb_build_object('cfg',v_cfg,'log',v_log);
end $$;

create or replace function public.rk_wa_simpan(p_token text, p jsonb) returns void
language plpgsql security definer set search_path=public,extensions as $$
begin
  perform rk_wa_cek(p_token);
  if coalesce(p->>'jam','') !~ '^([01][0-9]|2[0-3]):[0-5][0-9]$' then raise exception 'Jam kirim tidak valid'; end if;
  if p->>'zona' not in ('Asia/Jakarta','Asia/Makassar','Asia/Jayapura') then raise exception 'Zona waktu tidak valid'; end if;
  if coalesce(trim(p->>'token'),'')='' then p := p - 'token'; end if;
  update rk_wa set cfg = cfg || (p - 'adaToken') where id=1;
end $$;

create or replace function public.rk_wa_tes(p_token text, p_nomor text) returns void
language plpgsql security definer set search_path=public,extensions as $$
declare c jsonb; v_t text; v_tgl date; v_no text; v_sent int := 0;
begin
  perform rk_wa_cek(p_token);
  select cfg into c from rk_wa where id=1;
  v_t := coalesce(c->>'token','');
  if v_t='' then raise exception 'Simpan token Fonnte dulu'; end if;
  v_tgl := (now() at time zone coalesce(c->>'zona','Asia/Jakarta'))::date;
  for v_no in select trim(x) from unnest(regexp_split_to_array(coalesce(p_nomor,''), '[,;\n]+')) as x loop
    v_sent := v_sent + rk_wa_antre('tes|'||gen_random_uuid(), v_tgl, v_no, 'Tes', v_no,
      'Tes notifikasi Ruang Kursus berhasil ✅', v_t);
  end loop;
  if v_sent=0 then raise exception 'Nomor tidak valid'; end if;
end $$;

create or replace function public.rk_wa_sekarang(p_token text) returns int
language plpgsql security definer set search_path=public,extensions as $$
begin
  perform rk_wa_cek(p_token); perform rk_wa_hasil();
  delete from rk_wa_log where ok=false and kunci not like 'tag|%' and kunci not like 'lunas|%';
  return rk_wa_proses(true);
end $$;

create or replace function public.rk_wa_tagih_sekarang(p_token text) returns int
language plpgsql security definer set search_path=public,extensions as $$
begin
  perform rk_wa_cek(p_token); perform rk_wa_hasil();
  delete from rk_wa_log where ok=false and (kunci like 'tag|%' or kunci like 'lunas|%');
  return rk_wa_tagihan(true);
end $$;

-- Kirim info akun & link aplikasi ke siswa baru lewat Fonnte server + catat di riwayat kirim
create or replace function public.rk_wa_daftar(p_token text, p_nama text, p_nomor text, p_pesan text) returns void
language plpgsql security definer set search_path=public,extensions as $$
declare c jsonb; v_t text; v_tgl date; v_nama text;
begin
  perform rk_wa_cek(p_token);
  select cfg into c from rk_wa where id=1;
  v_t := coalesce(c->>'token','');
  if v_t='' then raise exception 'Simpan token Fonnte dulu'; end if;
  if coalesce(trim(p_pesan),'')='' then raise exception 'Isi pesan pendaftaran tidak boleh kosong'; end if;
  v_tgl := (now() at time zone coalesce(c->>'zona','Asia/Jakarta'))::date;
  v_nama := coalesce(nullif(trim(p_nama),''), p_nomor);
  if rk_wa_antre('daftar|'||gen_random_uuid(), v_tgl, v_nama, 'Siswa baru', p_nomor, p_pesan, v_t)=0 then
    raise exception 'Nomor WhatsApp siswa tidak valid';
  end if;
end $$;

revoke all on function public.rk_wa_antre(text,date,text,text,text,text,text), public.rk_wa_hasil(),
  public.rk_wa_isi(text,jsonb), public.rk_wa_proses(boolean), public.rk_wa_tagihan(boolean),
  public.rk_wa_cron(), public.rk_wa_cek(text) from public, anon, authenticated;
grant execute on function public.rk_wa_muat(text), public.rk_wa_simpan(text,jsonb),
  public.rk_wa_tes(text,text), public.rk_wa_sekarang(text), public.rk_wa_tagih_sekarang(text),
  public.rk_wa_daftar(text,text,text,text) to anon, authenticated;

-- Cek jadwal otomatis tiap 5 menit
select cron.schedule('rk-wa','*/5 * * * *','select public.rk_wa_cron()');
