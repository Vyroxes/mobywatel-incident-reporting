import type { Ionicons } from '@expo/vector-icons';
import type { GlyphName, IconSpec, Layer } from './components/ServiceIcon';
import LeavesIcon, { LEAF_GREEN } from './components/LeavesIcon';

export type IconName = keyof typeof Ionicons.glyphMap;
export type Service = { id: string; title: string; icon: IconSpec };
export type ServiceSection = { title: string; items: Service[] };

/** Jedyna działająca usługa w makiecie — pod nią działa nasze zgłoszenie ze zdjęciem. */
export const VIOLATION_ID = 'naruszenie-srodowiskowe';

// Kolory grup jak na nagraniu ekranu mObywatela.
const PURPLE = '#8F5CF7';
const RED = '#EE3A5F';
const CORAL = '#F4566A';
const BLUE = '#3B78F2';
const LIGHT_BLUE = '#55B8F6';
const LAVENDER = '#B3C0F2';
const CYAN = '#49C1E9';
const TAN = '#D8BD8E';
const GREEN = LEAF_GREEN;
const YELLOW = '#F3CB47';

const BADGE = 14;
const glyph = (name: GlyphName, color: string, size?: number, x?: number, y?: number): Layer => ({ name, color, size, x, y });
/** Plakietka w rogu ikony (prawy dolny, prawy górny, lewy górny). */
const br = (name: GlyphName, color: string): Layer => ({ name, color, size: BADGE, x: 9, y: 8, ring: true });
const tr = (name: GlyphName, color: string): Layer => ({ name, color, size: BADGE, x: 9, y: -8, ring: true });
const tl = (name: GlyphName, color: string): Layer => ({ name, color, size: BADGE, x: -9, y: -8, ring: true });
/** Znak „wycięty” w ikonie — w kolorze tła pod nią. */
const cut = (name: GlyphName, size: number, x = 0, y = 0): Layer => ({ name, size, x, y });

/** Dwa listki, mniejszy i większy — jak w mObywatelu. */
export const VIOLATION_ICON: IconSpec = LeavesIcon;

const s = (id: string, title: string, ...icon: Layer[]): Service => ({ id, title, icon });

export const SECTIONS: ServiceSection[] = [
  {
    title: 'Ochrona danych',
    items: [
      s('zastrzez-pesel', 'Zastrzeż PESEL', glyph('shield-lock', PURPLE)),
      s('zastrzez-dokument', 'Zastrzeż dokument', glyph('card-text', PURPLE, 26, -2), br('shield-alert', PURPLE)),
      s('bezpiecznie-w-sieci', 'Bezpiecznie w sieci', glyph('hexagon', PURPLE), cut('web', 14)),
      s('sprawdz-dowod', 'Sprawdź dowód', glyph('card-account-details', PURPLE, 26, -2), br('check-circle', PURPLE)),
      s('sprawdz-pesel', 'Sprawdź PESEL', glyph('shield-search', PURPLE)),
    ],
  },
  {
    title: 'Bezpieczeństwo',
    items: [
      s('szkolenia-obronne', 'Szkolenia obronne', glyph('shield', RED), cut('handshake', 16, 0, -1)),
      s('poradnik', 'Poradnik bezpieczeństwa', glyph('book-open-blank-variant', RED), cut('exclamation-thick', 12, 0, 1)),
    ],
  },
  {
    title: 'Zdrowie',
    items: [
      s('zagrozenia-zdrowia', 'Zagrożenia zdrowia publicznego', glyph('virus', BLUE, 26, -2, -1), br('alert', RED)),
      s('recepty', 'Recepty', glyph('heart', CORAL)),
      s('ikp', 'mojeIKP', glyph('heart', '#2D68F5'), glyph('heart-half', '#5E8EFA')),
      s('pwz', 'PWZ diagnosty laboratoryjnego', glyph('card-account-details', CORAL)),
    ],
  },
  {
    title: 'Sprawy urzędowe',
    items: [
      s('ksiegi', 'Księgi wieczyste', glyph('home-search', LAVENDER)),
      s('odbior-paszportu', 'Odbiór paszportu', glyph('card-account-details', LAVENDER, 26, -2), br('arrow-down-circle', LAVENDER)),
      s('podpis-kwalifikowany', 'Podpis kwalifikowany', glyph('file-sign', LAVENDER, 26, -2), br('lock', LAVENDER)),
      s('zalatw-sprawe', 'Załatw sprawę', glyph('file-document', LAVENDER)),
      s('twoje-sprawy', 'Twoje sprawy', glyph('folder-open', LAVENDER)),
      s('odbior-dowodu', 'Odbiór dowodu', glyph('card-account-details', LAVENDER, 26, -2), br('arrow-down-circle', LAVENDER)),
      s('e-wizyta', 'E-wizyta w ZUS', glyph('monitor', LAVENDER, 26, -2, 1), tr('video', LAVENDER)),
      s('wybory', 'Wybory', glyph('vote', LAVENDER)),
      s('podpis-osobisty', 'Podpis osobisty', glyph('file-sign', LAVENDER)),
    ],
  },
  {
    title: 'Kierowca i pojazdy',
    items: [
      s('mstluczka', 'mStłuczka', glyph('car', BLUE, 26, 1, 1), tl('flash', RED)),
      s('sprawdz-oc', 'Sprawdź OC', glyph('car', BLUE, 26, -1, 1), tr('shield-check', LIGHT_BLUE)),
      s('punkty-karne', 'Punkty karne', glyph('thumb-down', BLUE, 24, -3), { name: 'wifi', color: RED, size: 14, x: 10, y: -1, rotate: 90 }),
      s('uprawnienia', 'Uprawnienia kierowcy', glyph('steering', BLUE, 26, -2, -1), br('check-circle', LIGHT_BLUE)),
      s('historia-pojazdu', 'Historia pojazdu', glyph('car', BLUE)),
    ],
  },
  {
    title: 'Opłaty i podatki',
    items: [
      s('eplatnosci', 'ePłatności', glyph('wallet', CYAN)),
      s('mandaty', 'Mandaty', glyph('receipt-text', CYAN)),
    ],
  },
  {
    title: 'Przedsiębiorca',
    items: [
      s('krs', 'Dane w KRS', glyph('folder', TAN)),
      s('firma', 'Firma', glyph('briefcase', TAN)),
    ],
  },
  {
    title: 'Środowisko',
    items: [
      { id: VIOLATION_ID, title: 'Naruszenie środowiskowe', icon: VIOLATION_ICON },
      s('jakosc-powietrza', 'Jakość powietrza', glyph('tree', GREEN, 26, -2), br('weather-windy', GREEN)),
      s('alert-powodziowy', 'Alert powodziowy', glyph('alert', GREEN, 20, 0, -4), glyph('waves', GREEN, 18, 0, 8)),
    ],
  },
  {
    title: 'Podróż',
    items: [
      s('odyseusz', 'Odyseusz', glyph('square-rounded', YELLOW, 26), cut('airplane', 16)),
      s('bezpieczny-autobus', 'Bezpieczny autobus', glyph('bus-side', YELLOW)),
      s('bilkom', 'Bilkom', glyph('bus', YELLOW)),
      s('karta-mka', 'Karta MKA', glyph('map-marker', YELLOW)),
    ],
  },
  {
    title: 'Inne',
    items: [s('internet', 'Dostęp do internetu', glyph('web', CYAN))],
  },
];
