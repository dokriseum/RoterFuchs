create table aktion.teilnahme (
    schicht_id     uuid        not null references aktion.schicht (id) on delete cascade,
    person_id      uuid        not null,
    status         text        not null check (status in ('ANGEMELDET', 'WARTELISTE')),
    angemeldet_am  timestamptz not null default clock_timestamp(),
    primary key (schicht_id, person_id)
);
