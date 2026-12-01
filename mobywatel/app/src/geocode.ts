import { Platform } from 'react-native';
import { Coords, validCoords } from './coords';

const NOMINATIM = 'https://nominatim.openstreetmap.org/search';

const NATIVE_HEADERS = { 'User-Agent': 'mobile-report-demo/1.0' };

export async function searchAddress(query: string): Promise<Coords | null> {
  const params = new URLSearchParams({ q: query, format: 'jsonv2', limit: '1', countrycodes: 'pl', 'accept-language': 'pl' });
  const res = await fetch(`${NOMINATIM}?${params}`, Platform.OS === 'web' ? undefined : { headers: NATIVE_HEADERS });
  if (!res.ok) return null;
  const [first] = (await res.json()) as { lat: string; lon: string }[];
  return first ? validCoords(Number(first.lat), Number(first.lon)) : null;
}
