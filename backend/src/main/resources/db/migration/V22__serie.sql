-- wiederkehrende Aktionen: jede Woche eine eigene Zeile, zusammengehalten über serie_id
alter table aktion.aktion add column serie_id uuid;

create index aktion_serie_idx on aktion.aktion (serie_id) where serie_id is not null;
