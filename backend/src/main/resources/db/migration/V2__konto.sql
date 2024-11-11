create schema konto;

create table konto.gliederung (
    id        uuid primary key,
    name      text not null,
    typ       text not null check (typ in ('BUND', 'LV', 'UB', 'KV', 'OV')),
    parent_id uuid references konto.gliederung (id)
);

create table konto.person (
    id          uuid primary key,
    anzeigename text        not null,
    art         text        not null default 'MITGLIED',
    angelegt_am timestamptz not null default now()
);

-- Rollen kommen aus dem Mitgliedernetz (quelle = MITGLIEDERNETZ) oder werden
-- lokal von der Koordination vergeben (quelle = LOKAL)
create table konto.rolle (
    person_id     uuid not null references konto.person (id) on delete cascade,
    gliederung_id uuid not null references konto.gliederung (id),
    rolle         text not null,
    quelle        text not null default 'MITGLIEDERNETZ',
    primary key (person_id, gliederung_id, rolle)
);
