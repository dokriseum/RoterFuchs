-- Adressen mit Haushaltszahl, z.B. aus ALKIS oder OSM, für die Routenplanung
create table gebiet.adresse (
    id        uuid primary key default gen_random_uuid(),
    strasse   text                   not null,
    hausnr    text                   not null,
    haushalte int                    not null default 1,
    position  geography(Point, 4326) not null,
    unique (strasse, hausnr)
);

create index adresse_position_idx on gebiet.adresse using gist (position);
