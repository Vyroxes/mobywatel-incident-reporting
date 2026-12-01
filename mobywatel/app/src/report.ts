import { Platform } from 'react-native';
import * as Location from 'expo-location';
import { Camera } from 'expo-camera';
import * as Crypto from 'expo-crypto';
import { ApiError, Coords, submitReport } from './api';

export class ReportError extends Error {}

export type Photo = { base64: string; fromCamera: boolean };

/**
 * Pyta o zgodę na lokalizację i aparat, a pozycję zaczyna ustalać w tle (zanim użytkownik zrobi zdjęcie).
 * Bez zgody na lokalizację zgłoszenie idzie bez miejsca.
 */
export async function prepareReport(): Promise<{ position: Promise<Coords | null> }> {
  const location = await Location.requestForegroundPermissionsAsync().catch(() => null);
  const cam = await Camera.requestCameraPermissionsAsync();
  // W przeglądarce bez kamerki zdjęcie wybiera się z dysku przyciskiem „Biblioteka”.
  if (!cam.granted && Platform.OS !== 'web') throw new ReportError('Zezwól aplikacji na użycie aparatu w ustawieniach telefonu.');
  return { position: location?.granted ? currentPosition() : Promise.resolve(null) };
}

async function currentPosition(): Promise<Coords | null> {
  try {
    const { coords } = await Location.getCurrentPositionAsync({ accuracy: Location.Accuracy.High });
    return { latitude: coords.latitude, longitude: coords.longitude };
  } catch {
    return null;
  }
}

/** Pozycja telefonu pasuje tylko do zdjęcia z aparatu. Zdjęcie z pliku mogło powstać gdzie indziej. */
export function photoCoords(photo: Photo, position: Promise<Coords | null>): Promise<Coords | null> {
  return photo.fromCamera ? position : Promise.resolve(null);
}

/** Wysyła zdjęcie z miejscem zdarzenia; zwraca numer zgłoszenia. */
export async function sendReport(photoBase64: string, coords: Coords | null): Promise<string> {
  try {
    const report = await submitReport({ photoBase64, coords, idempotencyKey: Crypto.randomUUID() });
    return report.number;
  } catch (e) {
    throw new ReportError(e instanceof ApiError ? e.message : 'Nie udało się wysłać zgłoszenia. Spróbuj ponownie.');
  }
}
