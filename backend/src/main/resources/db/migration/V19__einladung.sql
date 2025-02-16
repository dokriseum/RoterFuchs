-- NET-06: Interessierte vom Stand in die Abteilung holen
create table konto.einladung (
    token         text primary key,
    gliederung_id uuid        not null references konto.gliederung (id),
    von           uuid        not null,
    gueltig_bis   timestamptz not null,
    angenommen_am timestamptz
);
