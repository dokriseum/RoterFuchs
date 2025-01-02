create schema gebiet;

create table gebiet.gebiet (
    id            uuid primary key default gen_random_uuid(),
    gliederung_id uuid,
    art           text                          not null, -- WAHLKREIS, STIMMBEZIRK, ABTEILUNG, ROUTE
    schluessel    text,                                   -- z.B. Stimmbezirksnummer aus der Quelle
    name          text                          not null,
    flaeche       geography(MultiPolygon, 4326) not null,
    gueltig_von   date                          not null,
    gueltig_bis   date,
    quelle        text,
    importiert_am timestamptz                   not null default now()
);

create index gebiet_flaeche_idx on gebiet.gebiet using gist (flaeche);
create index gebiet_art_idx on gebiet.gebiet (art, schluessel);
