-- Eksport urzędów JST (gminy, powiaty, województwa) z tabeli institution do config/jst.yaml.
-- Dane pochodzą z importu „Bazy teleadresowej JST” MSWiA (źródło JST_IMPORT). Uruchomienie (bash, główny katalog repo):
--   docker compose exec -T -e PGCLIENTENCODING=UTF8 postgres sh -c 'psql -U "$POSTGRES_USER" -d reports -At \
--     -v ON_ERROR_STOP=1' < config/jst-export.sql > config/jst.yaml
-- to_json(...) zamienia tekst w skalar JSON w cudzysłowie, który jest też poprawnym skalarem YAML.
select line
from (select 0  as part,
             0  as kind_order,
             '' as area_key,
             format(E'# Urzędy JST z „Bazy teleadresowej JST” MSWiA: %s gmin, %s powiatów, %s województw (kopia z %s).\n'
                        || E'# Ładowane jako źródło JST_IMPORT, gdy w bazie nie ma jeszcze urzędów JST (pierwszy start,\n'
                        || E'# brak internetu); potem import tygodniowy (JST_IMPORT_CRON) odświeża dane w bazie.\n'
                        || E'# Nie edytuj ręcznie: poprawki wpisuj w institutions.yaml (źródło FILE wygrywa).\n'
                        || E'# Odświeżenie pliku: config/jst-export.sql.\n'
                        || E'\ninstitutions:',
                    count(*) filter (where kind = 'MUNICIPALITY'),
                    count(*) filter (where kind = 'COUNTY'),
                    count(*) filter (where kind = 'VOIVODESHIP'),
                    to_char(now(), 'DD.MM.YYYY')) as line
      from institution
      where source = 'JST_IMPORT'
      union all
      select 1,
             case kind when 'VOIVODESHIP' then 1 when 'COUNTY' then 2 else 3 end,
             area_key,
             format(E'  - kind: %s\n    areaKey: %s\n    name: %s\n    email: %s%s',
                    kind, to_json(area_key), to_json(name), coalesce(to_json(email)::text, ''),
                    case
                        when electronic_address is null then ''
                        else E'\n    electronicAddress: ' || to_json(electronic_address)::text
                        end)
      from institution
      where source = 'JST_IMPORT') entries
order by part, kind_order, area_key;
