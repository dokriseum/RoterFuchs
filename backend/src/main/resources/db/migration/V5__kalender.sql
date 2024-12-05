-- geheimer Link für den abonnierbaren Kalender (AKT-10), ohne Login abrufbar
create table aktion.kalender_abo (
    person_id uuid primary key,
    token     text        not null unique,
    erstellt  timestamptz not null default now()
);
