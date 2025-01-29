create schema material;

create table material.gegenstand (
    id            uuid primary key default gen_random_uuid(),
    gliederung_id uuid not null,
    name          text not null,
    art           text not null default 'LEIHEN', -- LEIHEN oder VERBRAUCH (Flyer usw.)
    anzahl        int  not null default 1,         -- bei VERBRAUCH: Bestand in Stück
    knapp_ab      int,
    lagerort      text
);

create table material.ausleihe (
    id            uuid primary key default gen_random_uuid(),
    gegenstand_id uuid        not null references material.gegenstand (id) on delete cascade,
    person_id     uuid        not null,
    aktion_id     uuid,
    anzahl        int         not null default 1,
    bis           timestamptz,
    zurueck_am    timestamptz
);
