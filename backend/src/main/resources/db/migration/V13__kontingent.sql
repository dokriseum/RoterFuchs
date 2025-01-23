-- vom Bezirksamt genehmigte Anzahl, getrennt nach normalen Plakaten und Großflächen
create table plakat.kontingent (
    gliederung_id uuid not null,
    art           text not null, -- PLAKAT, GROSSFLAECHE
    genehmigt     int  not null,
    primary key (gliederung_id, art)
);

create table plakat.material (
    gliederung_id uuid primary key,
    bestellt      int not null default 0
);

alter table plakat.motiv add column tausch_ab date;
