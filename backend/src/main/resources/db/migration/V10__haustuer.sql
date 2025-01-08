create schema haustuer;

create table haustuer.kampagne (
    id            uuid primary key default gen_random_uuid(),
    gliederung_id uuid  not null,
    titel         text  not null,
    beschreibung  text,
    bis           date,
    fragen        jsonb not null default '[]'
);

create table haustuer.zusatzfrage (
    kampagne_id   uuid  not null references haustuer.kampagne (id) on delete cascade,
    gliederung_id uuid  not null,
    frage         jsonb not null
);

create table haustuer.route (
    id            uuid primary key default gen_random_uuid(),
    kampagne_id   uuid not null references haustuer.kampagne (id),
    gliederung_id uuid not null,
    gebiet_id     uuid,
    name          text not null
);

create table haustuer.route_person (
    route_id  uuid not null references haustuer.route (id) on delete cascade,
    person_id uuid not null,
    primary key (route_id, person_id)
);

create table haustuer.tuer (
    id          uuid primary key default gen_random_uuid(),
    route_id    uuid                   not null references haustuer.route (id) on delete cascade,
    strasse     text                   not null,
    hausnr      text                   not null,
    klingeln    int                    not null default 1,
    position    geography(Point, 4326) not null,
    reihenfolge int                    not null
);

create table haustuer.besuch (
    tuer_id  uuid primary key references haustuer.tuer (id) on delete cascade,
    ergebnis text        not null,
    am       timestamptz not null default now(),
    von      uuid        not null
);

-- Absichtlich ohne Tür und ohne Person, nur Route und Tag (DS-02)
create table haustuer.antwort (
    route_id uuid not null references haustuer.route (id) on delete cascade,
    frage_id text not null,
    antwort  text not null,
    tag      date not null
);
