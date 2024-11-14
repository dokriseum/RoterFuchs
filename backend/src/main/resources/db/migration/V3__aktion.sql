create schema aktion;

create table aktion.aktion (
    id                 uuid primary key     default gen_random_uuid(),
    gliederung_id      uuid        not null,
    typ                text        not null,
    titel              text        not null,
    ort_text           text,
    ort                geography(Point, 4326),
    beginn             timestamptz not null,
    ende               timestamptz not null,
    treffpunkt         text,
    personen_benoetigt int,
    material           text,
    ansprechperson_id  uuid,
    sichtbarkeit       text        not null default 'GLIEDERUNG',
    angelegt_von       uuid        not null,
    angelegt_am        timestamptz not null default now(),
    check (ende > beginn)
);

create index aktion_ort_idx on aktion.aktion using gist (ort);
create index aktion_gliederung_beginn_idx on aktion.aktion (gliederung_id, beginn);

create table aktion.schicht (
    id        uuid primary key     default gen_random_uuid(),
    aktion_id uuid        not null references aktion.aktion (id) on delete cascade,
    beginn    timestamptz not null,
    ende      timestamptz not null,
    plaetze   int         not null default 2
);
