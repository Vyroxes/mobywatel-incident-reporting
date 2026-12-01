import { Platform } from 'react-native';
import * as Location from 'expo-location';
import { Coords, validCoords } from './coords';

const NOMINATIM = 'https://nominatim.openstreetmap.org/search';
/** Zasady Nominatim wymagają nazwy aplikacji; przeglądarka wysyła swój nagłówek sama i nie pozwala go zmienić. */
const NATIVE_HEADERS = { 'User-Agent': 'mobile-report-demo/1.0' };

/**
 * Adres → współrzędne. Telefon pyta swój geokoder (Apple na iOS, Google na Androidzie); Android wymaga do tego zgody
 * na lokalizację, więc bez niej — i w przeglądarce — pytamy Nominatim (OSM). Jedno zapytanie po zatwierdzeniu, bez podpowiedzi.
 */
export async function searchAddress(query: string): Promise<Coords | null> {
  const fromDevice = Platform.OS === 'web' ? null : await deviceGeocoder(query);
  return fromDevice ?? nominatim(query);
}

async function deviceGeocoder(query: string): Promise<Coords | null> {
  try {
    const [first] = await Location.geocodeAsync(query);
    return first ? validCoords(first.latitude, first.longitude) : null;
  } catch {
    return null;
  }
}

async function nominatim(query: string): Promise<Coords | null> {
  const params = new URLSearchParams({ q: query, format: 'jsonv2', limit: '1', countrycodes: 'pl', 'accept-language': 'pl' });
  const res = await fetch(`${NOMINATIM}?${params}`, Platform.OS === 'web' ? undefined : { headers: NATIVE_HEADERS });
  if (!res.ok) return null;
  const [first] = (await res.json()) as { lat: string; lon: string }[];
  return first ? validCoords(Number(first.lat), Number(first.lon)) : null;
}
