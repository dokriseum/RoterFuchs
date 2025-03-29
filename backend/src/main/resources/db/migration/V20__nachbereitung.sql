-- AKT-11
create table aktion.nachbereitung (
    aktion_id     uuid primary key references aktion.aktion (id) on delete cascade,
    teilnehmende  int         not null default 0,
    flyer         int         not null default 0,
    plakate       int         not null default 0,
    gespraeche    int         not null default 0,
    freitext      text,
    -- TODO Fotos, erstmal nur die Anzahl die jemand gemacht hat
    fotos         int         not null default 0,
    von           uuid        not null,
    am            timestamptz not null default now()
);
