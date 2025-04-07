-- Wochenmarkt, ab dem nächsten Samstag sechs Wochen lang, 9 bis 12 Uhr Berliner Zeit
with termine as (
    select w,
           ('30000000-0000-0000-0000-0000000001' || lpad(w::text, 2, '0'))::uuid as id,
           (date_trunc('week', now() at time zone 'Europe/Berlin') + interval '1 week 5 days 9 hours' + w * interval '1 week')
               at time zone 'Europe/Berlin' as beginn
    from generate_series(0, 5) w
)
insert into aktion.aktion (id, gliederung_id, typ, titel, ort_text, ort, beginn, ende, treffpunkt, personen_benoetigt,
                           sichtbarkeit, angelegt_von, serie_id)
select id, '00000000-0000-0000-0000-000000001111', 'INFOSTAND', 'Wochenmarkt Roedeliusplatz', 'Roedeliusplatz',
       st_setsrid(st_makepoint(13.4886, 52.5175), 4326)::geography,
       beginn, beginn + interval '3 hours', 'vor der Glaubenskirche', 4, 'OEFFENTLICH',
       '2b1d6a1e-6f0e-4d7a-9a51-0c6f3c1f9a01', '3000000a-0000-0000-0000-000000000001'
from termine
on conflict (id) do nothing;

insert into aktion.schicht (aktion_id, beginn, ende, plaetze)
select a.id, a.beginn, a.ende, 4
from aktion.aktion a
where a.serie_id = '3000000a-0000-0000-0000-000000000001'
  and not exists (select 1 from aktion.schicht s where s.aktion_id = a.id);
