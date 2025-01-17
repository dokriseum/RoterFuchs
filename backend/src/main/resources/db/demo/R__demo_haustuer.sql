insert into haustuer.kampagne (id, gliederung_id, titel, beschreibung, bis, fragen) values (
    '20000000-0000-0000-0000-000000000001',
    '00000000-0000-0000-0000-000000000011',
    'Bezahlbar wohnen',
    '3 Fragen vom Landesverband, 1 Zusatzfrage von eurer Abteilung',
    '2025-02-28',
    '[
      {"id": "thema", "text": "Welches Thema ist hier im Kiez gerade am wichtigsten?",
       "antworten": ["Mieten und Wohnen", "Bus, Bahn, Radwege", "Kitas und Schulen", "Sicherheit", "Etwas anderes"]},
      {"id": "miete", "text": "Ist Ihre Miete in den letzten zwei Jahren gestiegen?",
       "antworten": ["Ja, deutlich", "Ja, etwas", "Nein", "Keine Angabe"]},
      {"id": "waehlen", "text": "Wissen Sie schon, ob Sie am 23. Februar wählen gehen?",
       "antworten": ["Ja", "Vielleicht", "Nein", "Keine Angabe"]}
    ]'
) on conflict (id) do nothing;

insert into haustuer.zusatzfrage (kampagne_id, gliederung_id, frage)
select '20000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000001111',
       '{"id": "abt-bahnhof", "text": "Kennen Sie die Pläne für den Bahnhof Rummelsburg?", "antworten": ["Ja", "Nein"]}'
where not exists (select 1 from haustuer.zusatzfrage where gliederung_id = '00000000-0000-0000-0000-000000001111');

insert into haustuer.route (id, kampagne_id, gliederung_id, name) values
    ('21000000-0000-0000-0000-000000000003', '20000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000001111', 'Route 3 · Kaskelkiez'),
    ('21000000-0000-0000-0000-000000000004', '20000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000001111', 'Route 4 · Türrschmidtstraße')
on conflict (id) do nothing;

insert into haustuer.route_person (route_id, person_id) values
    ('21000000-0000-0000-0000-000000000003', '2b1d6a1e-6f0e-4d7a-9a51-0c6f3c1f9a01'),
    ('21000000-0000-0000-0000-000000000003', '1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c05')
on conflict do nothing;

-- Kaskelstraße 2-24 gerade, Koordinaten grob
insert into haustuer.tuer (id, route_id, strasse, hausnr, klingeln, position, reihenfolge)
select md5('tuer-3-' || n)::uuid, '21000000-0000-0000-0000-000000000003', 'Kaskelstr.', (n * 2)::text,
       case when n % 3 = 0 then 6 else 3 end,
       st_setsrid(st_makepoint(13.4768 + n * 0.0003, 52.5002), 4326)::geography, n
from generate_series(1, 12) n
on conflict (id) do nothing;

insert into haustuer.tuer (id, route_id, strasse, hausnr, klingeln, position, reihenfolge)
select md5('tuer-4-' || n)::uuid, '21000000-0000-0000-0000-000000000004', 'Türrschmidtstr.', n::text, 4,
       st_setsrid(st_makepoint(13.4790, 52.4985 + n * 0.0002), 4326)::geography, n
from generate_series(1, 16) n
on conflict (id) do nothing;

update haustuer.kampagne set leitfaden_stand = '2025-01-01', leitfaden = '{
  "einstieg": "„Guten Tag, ich bin aus der Nachbarschaft und für die SPD unterwegs. Haben Sie zwei Minuten?“",
  "kernbotschaft": "Hier steht die Botschaft, die die Kampagnenleitung für „Bezahlbar wohnen“ vorgibt. Platzhalter für den Test.",
  "einwaende": [
    {"satz": "„Ihr seid doch alle gleich.“", "antwort": "Zuhören, nicht streiten. Fragen, was die Person konkret ärgert, und das als Anliegen aufnehmen, wenn sie möchte."},
    {"satz": "„Ich wähle sowieso nicht.“", "antwort": "Nicht überreden. Auf Briefwahl und den Wahl-O-Mat hinweisen, Material dalassen."},
    {"satz": "„Was habt ihr hier je gemacht?“", "antwort": "Ein Beispiel aus dem Bezirk nennen, das ihr kennt. Wenn ihr keins wisst: ehrlich sagen und nachfragen."}
  ],
  "unangenehm": "Wird es unangenehm: freundlich verabschieden, weitergehen, Vorfall in der App melden. Geht immer zu zweit."
}'
where id = '20000000-0000-0000-0000-000000000001';

-- ein paar Adressen im Kaskelkiez für "Gebiet aufteilen"
insert into gebiet.adresse (strasse, hausnr, haushalte, position)
select s.strasse, n::text, 2 + (n * 7) % 9,
       st_setsrid(st_makepoint(s.lon + n * s.dlon, s.lat + n * s.dlat), 4326)::geography
from (values ('Kaskelstr.', 13.4765, 52.5000, 0.00015, 0.0),
             ('Lückstr.', 13.4760, 52.4990, 0.00018, 0.0),
             ('Nöldnerstr.', 13.4800, 52.5010, 0.0, -0.00012)) s(strasse, lon, lat, dlon, dlat),
     generate_series(1, 30) n
on conflict (strasse, hausnr) do nothing;
