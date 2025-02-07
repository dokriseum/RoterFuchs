alter table anliegen.anliegen add column stelle text; -- ABTEILUNG, KANDIDIERENDE, FRAKTION, FACHREFERAT

-- RUE-03 verlangt den Text, nicht nur den Zeitpunkt
alter table anliegen.kontakt add column einwilligung_text text;
