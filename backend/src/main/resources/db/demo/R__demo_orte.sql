-- Bewertungen in Friedrichsfelde, feste ids damit es beim erneuten Lauf nicht doppelt wird
insert into ort.bewertung (id, gliederung_id, name, position, typ, sterne, gruende, von, am) values
    ('50000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000001111', 'Nöldnerplatz, Ausgang S-Bahn',
     st_setsrid(st_makepoint(13.4851, 52.5034), 4326)::geography, 'INFOSTAND', 5, '{LAUFKUNDSCHAFT,WETTERSCHUTZ}',
     '2b1d6a1e-6f0e-4d7a-9a51-0c6f3c1f9a01', '2025-01-18 10:30+01'),
    ('50000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000001111', 'Nöldnerplatz, Ausgang S-Bahn',
     st_setsrid(st_makepoint(13.4853, 52.5035), 4326)::geography, 'INFOSTAND', 4, '{LAUFKUNDSCHAFT}',
     '9e8d7c65-4b3a-4219-8f7e-1a2b3c4d5e04', '2025-02-08 11:15+01'),
    ('50000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000001111', 'U-Bhf. Friedrichsfelde, Ausgang Schloßstr.',
     st_setsrid(st_makepoint(13.5128, 52.5057), 4326)::geography, 'INFOSTAND', 4, '{STROM}',
     '7c3e2f10-1b8d-4c55-8f0e-5d2a9b7c4e02', '2025-02-01 09:45+01'),
    ('50000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000001111', 'Kaskelkiez, Kreuzung Türrschmidtstr.',
     st_setsrid(st_makepoint(13.4741, 52.5021), 4326)::geography, 'VERTEILEN', 3, '{KONFLIKTE}',
     '1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c05', '2025-02-15 16:20+01'),
    ('50000000-0000-0000-0000-000000000005', '00000000-0000-0000-0000-000000001111', 'Kaskelkiez, Kreuzung Türrschmidtstr.',
     st_setsrid(st_makepoint(13.4741, 52.5021), 4326)::geography, 'INFOSTAND', 2, '{KONFLIKTE,GENEHMIGUNG_SCHWIERIG}',
     '4f9a8b21-3c6d-4e70-b1a2-6e5f4d3c2b03', '2025-02-22 11:00+01')
on conflict (id) do nothing;
