create schema anliegen;

create table anliegen.anliegen (
    id                 uuid primary key default gen_random_uuid(),
    nummer             int generated always as identity (start with 300) unique,
    gliederung_id      uuid        not null,
    quelle             text        not null, -- HAUSTUER, INFOSTAND, VERANSTALTUNG
    thema              text        not null,
    text               text        not null,
    stimmbezirk        text,
    status             text        not null default 'NEU',
    zustaendig         text,
    frist              date,
    antwort_gewuenscht boolean     not null default false,
    token              text unique,
    erstellt           timestamptz not null default now(),
    von                uuid        not null
);

-- getrennt vom Anliegen, damit es ohne Kontakt weiterleben kann (RUE-03)
create table anliegen.kontakt (
    anliegen_id    uuid primary key references anliegen.anliegen (id) on delete cascade,
    vorname        text        not null,
    kontakt        text        not null,
    weg            text        not null default 'EMAIL',
    sprache        text        not null default 'de',
    eingewilligt   timestamptz not null
);

create table anliegen.verlauf (
    anliegen_id uuid        not null references anliegen.anliegen (id) on delete cascade,
    status      text        not null,
    text        text,
    am          timestamptz not null default now()
);
