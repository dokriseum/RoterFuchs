create schema ort;

-- ORT-01, ORT-02
create table ort.bewertung (
    id            uuid primary key default gen_random_uuid(),
    gliederung_id uuid        not null,
    name          text        not null,
    position      geography(Point, 4326) not null,
    typ           text        not null, -- INFOSTAND, VERTEILEN, PLAKAT
    sterne        int         not null check (sterne between 1 and 5),
    gruende       text[]      not null default '{}',
    von           uuid        not null,
    am            timestamptz not null default now()
);

create index bewertung_position_idx on ort.bewertung using gist (position);
