-- Ein Besuch gilt für das ganze Haus: wie viele Haushalte es wirklich hat,
-- wie viele aufgemacht haben und was an den offenen Türen passiert ist.
-- Bisher gab es nur ein Ergebnis pro Hausnummer.
alter table haustuer.besuch
    add column klingeln       int,
    add column geoeffnet      int,
    add column gespraeche     int not null default 0,
    add column material       int not null default 0,
    add column kein_interesse int not null default 0;

-- alte Besuche: eine Tür pro Haus, so gut es eben geht
update haustuer.besuch b
set klingeln       = t.klingeln,
    geoeffnet      = case when b.ergebnis = 'NICHT_GEOEFFNET' then 0 else 1 end,
    gespraeche     = case when b.ergebnis = 'GESPRAECH' then 1 else 0 end,
    material       = case when b.ergebnis = 'MATERIAL' then 1 else 0 end,
    kein_interesse = case when b.ergebnis = 'KEIN_INTERESSE' then 1 else 0 end
from haustuer.tuer t
where t.id = b.tuer_id;

alter table haustuer.besuch
    alter column klingeln set not null,
    alter column geoeffnet set not null,
    drop column ergebnis,
    add constraint besuch_geoeffnet check (klingeln > 0 and geoeffnet between 0 and klingeln),
    add constraint besuch_tueren check (gespraeche + material + kein_interesse = geoeffnet);
