create schema plakat;

create table plakat.motiv (
    id            uuid primary key default gen_random_uuid(),
    name          text    not null,
    beschreibung  text,
    aktiv         boolean not null default true,
    ersetzt_durch uuid references plakat.motiv (id)
);

-- id erzeugt das Handy, damit offline gesetzte Plakate beim Abgleich nicht doppelt ankommen
create table plakat.plakat (
    id                  uuid primary key,
    nummer              bigint generated always as identity unique,
    gliederung_id       uuid                   not null,
    motiv_id            uuid references plakat.motiv (id),
    format              text                   not null,
    traeger             text                   not null,
    position            geography(Point, 4326) not null,
    status              text                   not null default 'HAENGT',
    foto                text,
    gesetzt_von         uuid                   not null,
    gesetzt_am          timestamptz            not null,
    status_von          uuid                   not null,
    status_am           timestamptz            not null
);

create index plakat_position_idx on plakat.plakat using gist (position);
create index plakat_gliederung_idx on plakat.plakat (gliederung_id, status);

create table plakat.verlauf (
    plakat_id uuid        not null references plakat.plakat (id) on delete cascade,
    status    text        not null,
    von       uuid        not null,
    am        timestamptz not null
);
