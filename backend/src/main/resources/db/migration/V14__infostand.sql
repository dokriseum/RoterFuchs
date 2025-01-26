create table aktion.genehmigung (
    aktion_id    uuid primary key references aktion.aktion (id) on delete cascade,
    behoerde     text not null,
    aktenzeichen text,
    status       text not null default 'BEANTRAGT', -- BEANTRAGT, GENEHMIGT, ABGELEHNT
    bis          date
);

create table aktion.strichliste (
    aktion_id      uuid primary key references aktion.aktion (id) on delete cascade,
    gespraeche     int not null default 0,
    flyer          int not null default 0,
    unterstuetzende int not null default 0,
    geaendert      timestamptz not null default now()
);
