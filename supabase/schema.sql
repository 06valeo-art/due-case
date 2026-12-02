-- Due Case: tabelle, regole di accesso e funzioni.
-- Incolla tutto nel SQL Editor di Supabase e premi Run.

create table if not exists famiglie (
  id uuid primary key default gen_random_uuid(),
  codice text unique not null,
  nome_a text not null default 'Papà',
  nome_b text not null default 'Mamma',
  quota_a int not null default 50,
  ora_cambio text not null default '18:00',
  casa_a text not null default '',
  casa_b text not null default '',
  chiusure jsonb not null default '[]'::jsonb,
  created_at timestamptz not null default now()
);

create table if not exists membri (
  famiglia_id uuid not null references famiglie on delete cascade,
  user_id uuid not null references auth.users on delete cascade,
  ruolo text not null check (ruolo in ('A','B')),
  primary key (famiglia_id, user_id),
  unique (famiglia_id, ruolo),
  unique (user_id)
);

create or replace function public.is_membro(f uuid) returns boolean
language sql security definer stable set search_path = public as $$
  select exists (select 1 from membri where famiglia_id = f and user_id = auth.uid())
$$;

create table if not exists figli (
  id uuid primary key default gen_random_uuid(),
  famiglia_id uuid not null references famiglie on delete cascade,
  nome text not null,
  nascita date,
  scuola text not null default '',
  classe text not null default '',
  entrata text not null default '08:20',
  uscita text not null default '16:20',
  gs int[] not null default '{1,2,3,4,5}',
  no_sc boolean not null default false,
  pediatra text not null default '',
  tel_ped text not null default '',
  salute text not null default '',
  taglie text not null default '',
  scarpe text not null default '',
  contatti text not null default '',
  note text not null default '',
  created_at timestamptz not null default now()
);

create table if not exists giorni (
  famiglia_id uuid not null references famiglie on delete cascade,
  data date not null,
  figlio_id uuid not null references figli on delete cascade,
  chi text not null default 'U' check (chi in ('A','B','E','X','U')),
  dove text not null default '',
  con text not null default '',
  acc text not null default '',
  acc_n text not null default '',
  rit text not null default '',
  rit_n text not null default '',
  no_sc boolean not null default false,
  extra jsonb not null default '[]'::jsonb,
  autore text not null default '',
  updated_at timestamptz not null default now(),
  primary key (famiglia_id, data, figlio_id)
);

create table if not exists eventi (
  id uuid primary key default gen_random_uuid(),
  famiglia_id uuid not null references famiglie on delete cascade,
  data date not null,
  ora text not null default '',
  titolo text not null,
  figlio_id uuid references figli on delete set null,
  nota text not null default '',
  autore text not null default '',
  created_at timestamptz not null default now()
);

create table if not exists spese (
  id uuid primary key default gen_random_uuid(),
  famiglia_id uuid not null references famiglie on delete cascade,
  tipo text not null default 'spesa' check (tipo in ('spesa','rimborso')),
  data date not null default current_date,
  descr text not null default '',
  cent int not null check (cent > 0),
  cat text not null default 'Altro',
  figlio_id uuid references figli on delete set null,
  pagato text not null check (pagato in ('A','B')),
  quota_a int not null default 50,
  straord boolean not null default false,
  nota text not null default '',
  file_path text,
  stato text not null default 'attesa' check (stato in ('attesa','ok','no')),
  risp_nota text not null default '',
  autore text not null,
  created_at timestamptz not null default now()
);

create table if not exists messaggi (
  id bigint generated always as identity primary key,
  famiglia_id uuid not null references famiglie on delete cascade,
  autore text not null,
  testo text not null check (length(testo) between 1 and 4000),
  created_at timestamptz not null default now()
);

create table if not exists letture (
  famiglia_id uuid not null references famiglie on delete cascade,
  ruolo text not null,
  letto_at timestamptz not null default now(),
  primary key (famiglia_id, ruolo)
);

create table if not exists foto (
  id uuid primary key default gen_random_uuid(),
  famiglia_id uuid not null references famiglie on delete cascade,
  path text not null,
  didascalia text not null default '',
  figlio_id uuid references figli on delete set null,
  data date not null default current_date,
  autore text not null,
  created_at timestamptz not null default now()
);

create table if not exists documenti (
  id uuid primary key default gen_random_uuid(),
  famiglia_id uuid not null references famiglie on delete cascade,
  titolo text not null,
  cat text not null default 'Altro',
  figlio_id uuid references figli on delete set null,
  scadenza date,
  nota text not null default '',
  path text,
  autore text not null,
  created_at timestamptz not null default now()
);

alter table famiglie enable row level security;
alter table membri enable row level security;
alter table figli enable row level security;
alter table giorni enable row level security;
alter table eventi enable row level security;
alter table spese enable row level security;
alter table messaggi enable row level security;
alter table letture enable row level security;
alter table foto enable row level security;
alter table documenti enable row level security;

drop policy if exists fam_sel on famiglie;
create policy fam_sel on famiglie for select using (is_membro(id));
drop policy if exists fam_upd on famiglie;
create policy fam_upd on famiglie for update using (is_membro(id)) with check (is_membro(id));
drop policy if exists mem_sel on membri;
create policy mem_sel on membri for select using (is_membro(famiglia_id));

do $$
declare t text;
begin
  foreach t in array array['figli','giorni','eventi','spese','letture','foto','documenti'] loop
    execute format('drop policy if exists %I on %I', t || '_all', t);
    execute format('create policy %I on %I for all using (is_membro(famiglia_id)) with check (is_membro(famiglia_id))', t || '_all', t);
  end loop;
end $$;

-- I messaggi si possono solo leggere e scrivere: nessuno può modificarli o cancellarli.
drop policy if exists msg_sel on messaggi;
create policy msg_sel on messaggi for select using (is_membro(famiglia_id));
drop policy if exists msg_ins on messaggi;
create policy msg_ins on messaggi for insert with check (is_membro(famiglia_id));

create or replace function public.crea_famiglia(p_nome_a text, p_nome_b text) returns famiglie
language plpgsql security definer set search_path = public as $$
declare f famiglie; c text;
begin
  if auth.uid() is null then raise exception 'Accesso richiesto'; end if;
  if exists (select 1 from membri where user_id = auth.uid()) then raise exception 'Hai già una famiglia'; end if;
  loop
    c := upper(substr(translate(md5(random()::text || clock_timestamp()::text), '01lo', 'XYZW'), 1, 6));
    exit when not exists (select 1 from famiglie where codice = c);
  end loop;
  insert into famiglie (codice, nome_a, nome_b) values (c, coalesce(nullif(trim(p_nome_a), ''), 'Papà'), coalesce(nullif(trim(p_nome_b), ''), 'Mamma')) returning * into f;
  insert into membri (famiglia_id, user_id, ruolo) values (f.id, auth.uid(), 'A');
  return f;
end $$;

create or replace function public.unisciti(p_codice text) returns famiglie
language plpgsql security definer set search_path = public as $$
declare f famiglie;
begin
  if auth.uid() is null then raise exception 'Accesso richiesto'; end if;
  if exists (select 1 from membri where user_id = auth.uid()) then raise exception 'Hai già una famiglia'; end if;
  select * into f from famiglie where codice = upper(trim(p_codice));
  if not found then raise exception 'Codice non valido'; end if;
  if exists (select 1 from membri where famiglia_id = f.id and ruolo = 'B') then raise exception 'Questa famiglia è già completa'; end if;
  insert into membri (famiglia_id, user_id, ruolo) values (f.id, auth.uid(), 'B');
  return f;
end $$;

revoke all on function public.crea_famiglia(text, text) from public, anon;
revoke all on function public.unisciti(text) from public, anon;
grant execute on function public.crea_famiglia(text, text) to authenticated;
grant execute on function public.unisciti(text) to authenticated;

-- Spazio privato per scontrini, foto e documenti: ogni famiglia vede solo la sua cartella.
insert into storage.buckets (id, name, public) values ('file', 'file', false) on conflict (id) do nothing;
drop policy if exists file_sel on storage.objects;
create policy file_sel on storage.objects for select to authenticated using (bucket_id = 'file' and public.is_membro(((storage.foldername(name))[1])::uuid));
drop policy if exists file_ins on storage.objects;
create policy file_ins on storage.objects for insert to authenticated with check (bucket_id = 'file' and public.is_membro(((storage.foldername(name))[1])::uuid));
drop policy if exists file_del on storage.objects;
create policy file_del on storage.objects for delete to authenticated using (bucket_id = 'file' and public.is_membro(((storage.foldername(name))[1])::uuid));

-- Permessi per l'app (dal 2026 Supabase non li dà più in automatico).
grant usage on schema public to authenticated;
grant select, update on famiglie to authenticated;
grant select on membri to authenticated;
grant select, insert, update, delete on figli, giorni, eventi, spese, letture, foto, documenti to authenticated;
grant select, insert on messaggi to authenticated;
grant usage, select on all sequences in schema public to authenticated;
grant execute on function public.is_membro(uuid) to authenticated;

-- Permessi completi sulle tabelle: chi vede e modifica cosa lo decidono comunque le regole RLS sopra.
grant select, insert, update, delete, references, trigger on all tables in schema public to authenticated;
grant usage, select on all sequences in schema public to authenticated;
grant execute on all functions in schema public to authenticated;

-- Colori scelti dai genitori.
alter table famiglie add column if not exists colore_a text not null default '#EE6A4C';
alter table famiglie add column if not exists colore_b text not null default '#4877DD';

-- Eliminazione dell'account (richiesta dal Play Store).
create or replace function public.elimina_account() returns void
language plpgsql security definer set search_path = public as $$
declare f uuid;
begin
  if auth.uid() is null then raise exception 'Accesso richiesto'; end if;
  select famiglia_id into f from membri where user_id = auth.uid();
  delete from membri where user_id = auth.uid();
  if f is not null and not exists (select 1 from membri where famiglia_id = f) then
    delete from famiglie where id = f;
  end if;
  delete from auth.users where id = auth.uid();
end $$;
revoke all on function public.elimina_account() from public, anon;
grant execute on function public.elimina_account() to authenticated;
