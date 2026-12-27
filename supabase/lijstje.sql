-- Verlanglijstje open voor Odelia's andere Claude-project "Lijstje" (gekozen door Odelia, 27 dec 2026).
-- Plak dit één keer in Supabase: SQL Editor -> New query -> Run. Vaker mag ook.
--
-- wensen_open     = een leesbare kopie van alleen de wensen (NIET versleuteld). De app zet hem neer
--                   zolang de knop "Lijstje mag meelezen" aan staat, en haalt hem weg als die uit gaat.
-- wensen_postvak  = nieuwe wensen van Lijstje. De app haalt ze op en maakt het postvak daarna leeg.
-- verlanglijstje  = makkelijk leesbaar: één regel per wens.
-- De gewone sync (kompas_data) verandert niet en blijft versleuteld.

create table if not exists public.wensen_open (
  user_id    uuid        primary key default auth.uid() references auth.users (id) on delete cascade,
  wensen     jsonb       not null check (jsonb_typeof(wensen) = 'array'),
  updated_at timestamptz not null default now(),
  constraint niet_te_groot check (octet_length(wensen::text) < 1000000)
);

create table if not exists public.wensen_postvak (
  id           uuid        primary key default gen_random_uuid(),
  user_id      uuid        not null references auth.users (id) on delete cascade,
  naam         text        not null check (length(trim(naam)) between 1 and 200),
  soort        text        not null default 'Overig' check (soort in ('Kleding', 'Haken', 'Huis', 'Verzorging', 'Overig')),
  hartjes      int         not null default 0 check (hartjes between 0 and 3),
  prijs_cent   bigint      check (prijs_cent >= 0),
  links        text[]      not null default '{}',
  beschrijving text        not null default '' check (length(beschrijving) <= 2000),
  created_at   timestamptz not null default now()
);

-- De server zet de tijd.
drop trigger if exists kompas_tijd on public.wensen_open;
create trigger kompas_tijd before insert or update on public.wensen_open
  for each row execute function public.kompas_tijd();

-- Lijstje hoeft niet te weten wie de eigenaar is: er is maar één gebruiker. Zijn het er meer? Dan een fout.
create or replace function public.postvak_eigenaar() returns trigger
language plpgsql set search_path = '' as $$
begin
  if new.user_id is null then
    select user_id into strict new.user_id from public.kompas_data where onderdeel = 'wensen';
  end if;
  return new;
end $$;

drop trigger if exists postvak_eigenaar on public.wensen_postvak;
create trigger postvak_eigenaar before insert on public.wensen_postvak
  for each row execute function public.postvak_eigenaar();

-- Het slot: alleen de ingelogde eigenaar. Niet-ingelogd mag niks.
alter table public.wensen_open enable row level security;
alter table public.wensen_postvak enable row level security;

drop policy if exists "alleen eigen data" on public.wensen_open;
create policy "alleen eigen data" on public.wensen_open
  for all to authenticated
  using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);

drop policy if exists "alleen eigen data" on public.wensen_postvak;
create policy "alleen eigen data" on public.wensen_postvak
  for all to authenticated
  using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);

create or replace view public.verlanglijstje with (security_invoker = true) as
  select w ->> 'naam' as naam,
         w ->> 'soort' as soort,
         (w ->> 'hartjes')::int as hartjes,
         (w ->> 'gekocht')::boolean as gekocht,
         (w ->> 'prijs_cent')::bigint as prijs_cent,
         w ->> 'winkel' as winkel,
         w -> 'links' as links,
         w ->> 'beschrijving' as beschrijving,
         o.updated_at as bijgewerkt
  from public.wensen_open o, jsonb_array_elements(o.wensen) w;

revoke all on public.wensen_open, public.wensen_postvak, public.verlanglijstje from anon, authenticated;
grant select, insert, update, delete on public.wensen_open to authenticated;
grant select, delete on public.wensen_postvak to authenticated;
