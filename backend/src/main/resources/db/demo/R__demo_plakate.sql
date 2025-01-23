insert into plakat.motiv (id, name, beschreibung) values
    ('10000000-0000-0000-0000-00000000000a', 'Motiv A', 'Gesicht Wahlkreis'),
    ('10000000-0000-0000-0000-00000000000b', 'Motiv B', 'Mieten'),
    ('10000000-0000-0000-0000-00000000000c', 'Motiv C', 'Wählen gehen')
on conflict (id) do nothing;

-- 214 Plakate rund um Friedrichsfelde, damit die Karte was zu clustern hat
insert into plakat.plakat (id, gliederung_id, motiv_id, format, traeger, position, status,
                           gesetzt_von, gesetzt_am, status_von, status_am)
select md5('demo-plakat-' || i)::uuid,
       '00000000-0000-0000-0000-000000001111',
       (array ['10000000-0000-0000-0000-00000000000a', '10000000-0000-0000-0000-00000000000b',
           '10000000-0000-0000-0000-00000000000c'])[1 + i % 3]::uuid,
       case when i % 10 = 0 then 'A0' else 'A1' end,
       (array ['LATERNE', 'LATERNE', 'BAUM', 'ZAUN'])[1 + i % 4],
       st_setsrid(st_makepoint(13.49 + (random() - 0.5) * 0.06, 52.505 + (random() - 0.5) * 0.03), 4326)::geography,
       case when i % 23 = 0 then 'BESCHAEDIGT' when i % 71 = 0 then 'ENTWENDET' else 'HAENGT' end,
       '7c3e2f10-1b8d-4c55-8f0e-5d2a9b7c4e02', now() - (i || ' hours')::interval,
       '7c3e2f10-1b8d-4c55-8f0e-5d2a9b7c4e02', now() - (i || ' hours')::interval
from generate_series(1, 214) i
on conflict (id) do nothing;

insert into plakat.kontingent (gliederung_id, art, genehmigt) values
    ('00000000-0000-0000-0000-000000000111', 'PLAKAT', 200),
    ('00000000-0000-0000-0000-000000000111', 'GROSSFLAECHE', 150)
on conflict do nothing;

insert into plakat.material (gliederung_id, bestellt) values ('00000000-0000-0000-0000-000000001111', 300)
on conflict do nothing;

insert into plakat.motiv (id, name, beschreibung) values ('10000000-0000-0000-0000-00000000000d', 'Motiv D', 'Endspurt')
on conflict (id) do nothing;
update plakat.motiv set ersetzt_durch = '10000000-0000-0000-0000-00000000000d', tausch_ab = '2025-02-01'
where id = '10000000-0000-0000-0000-00000000000a';
