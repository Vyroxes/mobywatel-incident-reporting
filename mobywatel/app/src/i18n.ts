import type { Category, DelegationStatus, DeliveryChannel, ReportStatus } from './api';

/** Polskie etykiety kodów zwracanych przez backend. Backend nie wysyła tekstów, tylko kody. */

export const CATEGORY: Record<Category, string> = {
  WASTE: 'Odpady',
  WATER: 'Zanieczyszczona woda',
  NATURE: 'Szkoda w przyrodzie',
  AIR: 'Zanieczyszczone powietrze',
  ENERGY: 'Instalacja energetyczna',
  ROAD_DAMAGE: 'Dziura w drodze',
  FIRE: 'Ogień',
};

/** Tytuł zgłoszenia: rodzaj sprawy, a dla odrzuconego — że na zdjęciu nie ma naruszenia. */
export const reportTitle = ({ category, status }: { category: Category | null; status: ReportStatus }) =>
  status === 'REJECTED' ? 'Brak naruszenia' : category ? CATEGORY[category] : 'Ustalamy rodzaj sprawy';

type StatusInfo = { label: string; description: string; color: string };

export const REPORT_STATUS: Record<ReportStatus, StatusInfo> = {
  RECEIVED: { label: 'Oczekuje', description: 'Zgłoszenie przyjęte, za chwilę ustalimy właściwą służbę.', color: '#8C9BB0' },
  PROCESSING: { label: 'Ustalamy służbę', description: 'Rozpoznajemy zdjęcie i sprawdzamy, czyj to teren i kto musi zadziałać.', color: '#8C9BB0' },
  DELEGATED: { label: 'Przekazane', description: 'Sprawa jest u właściwej służby i czeka na przyjęcie.', color: '#F2B23E' },
  ACCEPTED: { label: 'Przyjęte przez służbę', description: 'Służba przyjęła sprawę i się nią zajmuje.', color: '#6FB6FF' },
  RESOLVED: { label: 'Załatwione', description: 'Służba zamknęła sprawę i dołączyła zdjęcie sprzątniętego miejsca.', color: '#2FA463' },
  NEEDS_REVIEW: { label: 'Do wyjaśnienia', description: 'Nie udało się przekazać sprawy żadnej służbie. Wyjaśniamy to.', color: '#FF8A3D' },
  EMERGENCY: { label: 'Dzwoń 112', description: 'Zagrożenie życia lub pożar zgłasza się pod numer 112.', color: '#E3243B' },
  NOT_PUBLIC_ROAD: { label: 'Droga niepubliczna', description: 'To nie jest droga publiczna, więc nie ma służby, do której można przekazać sprawę.', color: '#8C9BB0' },
  CANCELLED: { label: 'Anulowane', description: 'Służba anulowała zgłoszenie.', color: '#8C9BB0' },
  REJECTED: { label: 'Odrzucone', description: 'Na zdjęciu nie widać naruszenia środowiskowego ani uszkodzenia drogi, więc sprawy nie przekazaliśmy żadnej służbie.', color: '#8C9BB0' },
};

export const DELEGATION_STATUS: Record<DelegationStatus, string> = {
  PENDING: 'w wysyłce',
  NO_ADDRESS: 'brak adresu — sprawa poszła do odbiorcy zapasowego',
  SEND_FAILED: 'nie udało się wysłać — sprawa poszła do odbiorcy zapasowego',
  SENT: 'wysłane, czeka na przyjęcie',
  ACCEPTED: 'przyjęte',
  REJECTED: '„to nie nasze” — sprawa poszła dalej',
  CLOSED: 'zamknięte',
  CANCELLED: 'Anulowane',
};

export const DELIVERY_CHANNEL: Record<DeliveryChannel, string> = {
  E_DELIVERY: 'e-Doręczeniem',
  EMAIL: 'e-mailem',
};

export const REASON: Record<string, string> = {
  WASTE_ON_STATE_FOREST_LAND: 'Odpady leżą na gruncie Lasów Państwowych.',
  WASTE_IN_NATIONAL_PARK: 'Odpady leżą na terenie parku narodowego.',
  WASTE_ON_OTHER_LAND: 'Odpady leżą poza lasami państwowymi, więc odpowiada gmina.',
  WATER_POLLUTION: 'Wody Polskie są gospodarzem wód.',
  NATURE_DAMAGE: 'Gmina odpowiada za przyrodę na swoim terenie.',
  NATURE_DAMAGE_IN_NATIONAL_PARK: 'Miejsce leży w parku narodowym.',
  AIR_POLLUTION: 'Gmina kontroluje spalanie odpadów i dymiące kominy.',
  ENERGY_INFRASTRUCTURE: 'Gmina przekaże sprawę operatorowi sieci.',
  ROAD_NATIONAL: 'To droga krajowa.',
  ROAD_VOIVODESHIP: 'To droga wojewódzka.',
  ROAD_COUNTY: 'To droga powiatowa.',
  ROAD_MUNICIPAL: 'To droga gminna.',
  ROAD_FOREST: 'To droga leśna.',
  ROAD_CITY_WITH_COUNTY_RIGHTS: 'W mieście na prawach powiatu tą drogą zarządza prezydent miasta.',
  FALLBACK_NO_CATEGORY: 'Nie rozpoznaliśmy rodzaju sprawy, więc zajmie się nią odbiorca zapasowy.',
  FALLBACK_REGISTRY_UNAVAILABLE: 'Rejestry nie odpowiedziały, więc sprawę przekazaliśmy odbiorcy zapasowemu.',
  FALLBACK_ROAD_UNKNOWN: 'Nie ustaliliśmy zarządcy drogi, więc zajmie się tym odbiorca zapasowy.',
  FALLBACK_NO_ADDRESS: 'Właściwa służba nie ma adresu do e-Doręczeń ani e-mail, więc sprawę przekazaliśmy odbiorcy zapasowemu.',
  FALLBACK_REJECTED: 'Pierwsza służba odpisała, że to nie jej sprawa, więc przekazaliśmy ją dalej.',
  FALLBACK_ROUTING_FAILED: 'Wystąpił błąd, więc sprawę przekazaliśmy odbiorcy zapasowemu.',
};

export const PROTECTED_AREA: Record<string, string> = {
  NATIONAL_PARK: 'park narodowy',
  LANDSCAPE_PARK: 'park krajobrazowy',
  NATURE_RESERVE: 'rezerwat',
  NATURA_2000_HABITATS: 'Natura 2000',
  NATURA_2000_BIRDS: 'Natura 2000 (ptasia)',
  PROTECTED_LANDSCAPE: 'obszar chronionego krajobrazu',
  ECOLOGICAL_SITE: 'użytek ekologiczny',
  NATURE_LANDSCAPE_COMPLEX: 'zespół przyrodniczo-krajobrazowy',
};

export const formatDate = (iso: string | null, locale: string) =>
  iso ? new Date(iso).toLocaleString(locale, { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' }) : '';
