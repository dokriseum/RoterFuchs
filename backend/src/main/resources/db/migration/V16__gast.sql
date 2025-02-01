-- Mitmachen ohne Konto (AKT-04). Wird 30 Tage nach der Aktion gelöscht (DS-05)
create table aktion.gast (
    id            uuid primary key default gen_random_uuid(),
    schicht_id    uuid        not null references aktion.schicht (id) on delete cascade,
    vorname       text        not null,
    kontakt       text        not null,
    token         text        not null unique,
    erstellt      timestamptz not null default now(),
    bestaetigt_am timestamptz
);
