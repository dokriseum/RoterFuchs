insert into konto.gliederung (id, name, typ, parent_id) values
    ('00000000-0000-0000-0000-000000000001', 'Bundesebene', 'BUND', null),
    ('00000000-0000-0000-0000-000000000011', 'LV Berlin', 'LV', '00000000-0000-0000-0000-000000000001'),
    ('00000000-0000-0000-0000-000000000111', 'Kreis Lichtenberg', 'KV', '00000000-0000-0000-0000-000000000011'),
    ('00000000-0000-0000-0000-000000001111', 'Abt. Friedrichsfelde/Rummelsburg', 'OV', '00000000-0000-0000-0000-000000000111'),
    ('00000000-0000-0000-0000-000000001112', 'Abt. Karlshorst', 'OV', '00000000-0000-0000-0000-000000000111')
on conflict (id) do nothing;

insert into konto.person (id, anzeigename, art) values
    ('2b1d6a1e-6f0e-4d7a-9a51-0c6f3c1f9a01', 'Helga Meier', 'MITGLIED'),
    ('7c3e2f10-1b8d-4c55-8f0e-5d2a9b7c4e02', 'Mehmet Yılmaz', 'MITGLIED'),
    ('4f9a8b21-3c6d-4e70-b1a2-6e5f4d3c2b03', 'Jana Krüger', 'MITGLIED'),
    ('9e8d7c65-4b3a-4219-8f7e-1a2b3c4d5e04', 'Lea Schulz', 'MITGLIED'),
    ('1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c05', 'Tom Becker', 'UNTERSTUETZER')
on conflict (id) do nothing;

insert into konto.rolle (person_id, gliederung_id, rolle) values
    ('2b1d6a1e-6f0e-4d7a-9a51-0c6f3c1f9a01', '00000000-0000-0000-0000-000000001111', 'MITGLIED'),
    ('2b1d6a1e-6f0e-4d7a-9a51-0c6f3c1f9a01', '00000000-0000-0000-0000-000000000111', 'KOORDINATION'),
    ('2b1d6a1e-6f0e-4d7a-9a51-0c6f3c1f9a01', '00000000-0000-0000-0000-000000000011', 'MITGLIED'),
    ('7c3e2f10-1b8d-4c55-8f0e-5d2a9b7c4e02', '00000000-0000-0000-0000-000000001111', 'MITGLIED'),
    ('4f9a8b21-3c6d-4e70-b1a2-6e5f4d3c2b03', '00000000-0000-0000-0000-000000000011', 'KAMPAGNENLEITUNG'),
    ('9e8d7c65-4b3a-4219-8f7e-1a2b3c4d5e04', '00000000-0000-0000-0000-000000001112', 'MITGLIED'),
    ('9e8d7c65-4b3a-4219-8f7e-1a2b3c4d5e04', '00000000-0000-0000-0000-000000000111', 'KANDIDIERENDE'),
    ('1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c05', '00000000-0000-0000-0000-000000001111', 'UNTERSTUETZER')
on conflict do nothing;

-- Infostand mit Genehmigung zum Ausprobieren, immer am nächsten Samstag
insert into aktion.aktion (id, gliederung_id, typ, titel, ort_text, ort, beginn, ende, treffpunkt, personen_benoetigt, sichtbarkeit, angelegt_von)
values ('30000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000001111', 'INFOSTAND', 'Nöldnerplatz, am S-Bahnhof', 'Nöldnerplatz',
        st_setsrid(st_makepoint(13.4855, 52.5036), 4326)::geography,
        date_trunc('week', now()) + interval '5 days 10 hours', date_trunc('week', now()) + interval '5 days 14 hours',
        'Ausgang S-Bahn', 6, 'OEFFENTLICH', '2b1d6a1e-6f0e-4d7a-9a51-0c6f3c1f9a01')
on conflict (id) do nothing;

insert into aktion.schicht (id, aktion_id, beginn, ende, plaetze)
select '30000000-0000-0000-0000-0000000000a1', '30000000-0000-0000-0000-000000000001', beginn, beginn + interval '2 hours', 3
from aktion.aktion where id = '30000000-0000-0000-0000-000000000001'
on conflict (id) do nothing;
insert into aktion.schicht (id, aktion_id, beginn, ende, plaetze)
select '30000000-0000-0000-0000-0000000000a2', '30000000-0000-0000-0000-000000000001', beginn + interval '2 hours', ende, 3
from aktion.aktion where id = '30000000-0000-0000-0000-000000000001'
on conflict (id) do nothing;

insert into aktion.genehmigung (aktion_id, behoerde, aktenzeichen, status, bis)
values ('30000000-0000-0000-0000-000000000001', 'Bezirksamt Lichtenberg', 'LI-2025-0118', 'GENEHMIGT', '2025-03-31')
on conflict do nothing;

insert into material.gegenstand (id, gliederung_id, name, art, anzahl, knapp_ab, lagerort) values
    ('40000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000001111', 'Pavillon', 'LEIHEN', 2, null, 'Lager Kreisbüro'),
    ('40000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000001111', 'Klapptisch', 'LEIHEN', 3, null, 'Lager Kreisbüro'),
    ('40000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000001111', 'Flyer „Bezahlbar wohnen“', 'VERBRAUCH', 1200, 2000, 'Lager Kreisbüro'),
    ('40000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000001111', 'Kugelschreiber', 'VERBRAUCH', 300, 100, 'Lager Kreisbüro'),
    ('40000000-0000-0000-0000-000000000005', '00000000-0000-0000-0000-000000001111', 'Sonnenschirm', 'LEIHEN', 1, null, 'Lager Kreisbüro')
on conflict (id) do nothing;

insert into material.ausleihe (id, gegenstand_id, person_id, aktion_id, bis) values
    ('41000000-0000-0000-0000-000000000001', '40000000-0000-0000-0000-000000000001', '7c3e2f10-1b8d-4c55-8f0e-5d2a9b7c4e02',
     '30000000-0000-0000-0000-000000000001', date_trunc('week', now()) + interval '5 days 18 hours'),
    ('41000000-0000-0000-0000-000000000002', '40000000-0000-0000-0000-000000000005', '9e8d7c65-4b3a-4219-8f7e-1a2b3c4d5e04', null, null)
on conflict (id) do nothing;
