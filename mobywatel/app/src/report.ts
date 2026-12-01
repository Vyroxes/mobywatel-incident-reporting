import { Platform } from 'react-native';
import * as Location from 'expo-location';
import { Camera } from 'expo-camera';
import * as Crypto from 'expo-crypto';
import { ApiError, submitReport } from './api';
import type { Coords } from './coords';

export class ReportError extends Error {}

/** Zdjęcie do zgłoszenia: z aparatu (miejsce = GPS telefonu) albo z pliku (miejsce z metadanych EXIF, o ile są). */
export type Photo = { base64: string; fromCamera: boolean; embedded: Coords | null };

/**
 * Pyta o zgodę na lokalizację i aparat, a pozycję zaczyna ustalać w tle (zanim użytkownik zrobi zdjęcie).
 * Bez zgody na lokalizację da się zgłosić: zdjęcie z pliku niesie ją w metadanych albo miejsce wskazuje się na mapie.
 */
export async function prepareReport(): Promise<{ position: Promise<Coords | null> }> {
  const location = await Location.requestForegroundPermissionsAsync().catch(() => null);
  const cam = await Camera.requestCameraPermissionsAsync();
  // W przeglądarce bez kamerki zdjęcie wybiera się z dysku przyciskiem „Biblioteka”.
  if (!cam.granted && Platform.OS !== 'web') throw new ReportError('Zezwól aplikacji na użycie aparatu w ustawieniach telefonu.');
  return { position: location?.granted ? currentPosition() : Promise.resolve(null) };
}

/** „Użyj mojej lokalizacji”: pyta o zgodę (jeśli jej nie ma) i zwraca pozycję telefonu albo null. */
export async function locate(): Promise<Coords | null> {
  const location = await Location.requestForegroundPermissionsAsync().catch(() => null);
  return location?.granted ? currentPosition() : null;
}

async function currentPosition(): Promise<Coords | null> {
  try {
    const { coords } = await Location.getCurrentPositionAsync({ accuracy: Location.Accuracy.High });
    return { latitude: coords.latitude, longitude: coords.longitude };
  } catch {
    return null;
  }
}

/** Miejsce zdarzenia: zdjęcie z aparatu → GPS telefonu, zdjęcie z pliku → metadane. null = użytkownik musi je wskazać. */
export function photoCoords(photo: Photo, position: Promise<Coords | null>): Promise<Coords | null> {
  return photo.fromCamera ? position : Promise.resolve(photo.embedded);
}

/** Wysyła zdjęcie z miejscem zdarzenia; zwraca numer zgłoszenia. */
export async function sendReport(photoBase64: string, coords: Coords): Promise<string> {
  try {
    const report = await submitReport({ photoBase64, coords, idempotencyKey: Crypto.randomUUID() });
    return report.number;
  } catch (e) {
    throw new ReportError(e instanceof ApiError ? e.message : 'Nie udało się wysłać zgłoszenia. Spróbuj ponownie.');
  }
}
