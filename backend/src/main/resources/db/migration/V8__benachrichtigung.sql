create schema benachrichtigung;

create table benachrichtigung.einstellung (
    person_id uuid primary key,
    spontan   boolean not null default false,
    abends    boolean not null default false,
    -- grob, wird in der App auf ~500 m gerundet
    wohnort   geography(Point, 4326)
);

create table benachrichtigung.nachricht (
    id           uuid primary key default gen_random_uuid(),
    person_id    uuid        not null,
    titel        text        not null,
    text         text        not null,
    aktion_id    uuid,
    erstellt     timestamptz not null default now(),
    zustellen_ab timestamptz not null,
    gelesen_am   timestamptz
);

create index nachricht_person_idx on benachrichtigung.nachricht (person_id, zustellen_ab);
