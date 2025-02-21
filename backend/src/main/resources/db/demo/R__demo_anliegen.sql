-- ein paar Anliegen, damit die Koordination in Lichtenberg was sieht
with neu as (
    insert into anliegen.anliegen (id, gliederung_id, quelle, thema, text, stimmbezirk, status, stelle, zustaendig, frist, erstellt, von)
    values
        ('40000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000001111', 'HAUSTUER', 'Wohnen',
         'Hausverwaltung reagiert seit Monaten nicht auf Schimmel im Treppenhaus.', '1104', 'NEU', null, null, null,
         now() - interval '2 days', '9e8d7c65-4b3a-4219-8f7e-1a2b3c4d5e04'),
        ('40000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000001111', 'INFOSTAND', 'Bus und Bahn',
         'Aufzug am S-Bahnhof Nöldnerplatz ist schon wieder kaputt.', '1102', 'WEITERGELEITET', 'FRAKTION', 'Fraktion', current_date + 9,
         now() - interval '5 days', '2b1d6a1e-6f0e-4d7a-9a51-0c6f3c1f9a01'),
        ('40000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000001112', 'VERANSTALTUNG', 'Kita und Schule',
         'Zu wenige Kitaplätze in Karlshorst, Wartezeit über ein Jahr.', null, 'NEU', null, null, null,
         now() - interval '1 day', '7c3e2f10-1b8d-4c55-8f0e-5d2a9b7c4e02')
    on conflict (id) do nothing
    returning id, status, erstellt
)
insert into anliegen.verlauf (anliegen_id, status, text, am)
select id, 'NEU', null, erstellt from neu
union all
select id, 'WEITERGELEITET', 'an Fraktion', erstellt + interval '1 day' from neu where status = 'WEITERGELEITET';
