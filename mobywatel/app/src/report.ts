import { Platform } from 'react-native';
import { Camera } from 'expo-camera';
import * as Crypto from 'expo-crypto';
import { ApiError, submitReport } from './api';
import type { Coords } from './coords';
import type { ReportDraft } from './reportDraft';

export class ReportError extends Error {}

/** Zdjęcie do zgłoszenia i miejsce z jego metadanych. null = zdjęcie go nie ma, użytkownik musi je wskazać. */
export type Photo = { base64: string; coords: Coords | null };

export type ReportSubmission = Parameters<typeof submitReport>[0];

export function newReportDraft(photo: Photo): ReportDraft {
  return { ...photo, idempotencyKey: Crypto.randomUUID(), submissionStarted: false };
}

/** Pyta o zgodę na aparat. O lokalizację nie pyta: miejsce zdarzenia pochodzi ze zdjęcia albo od użytkownika. */
export async function prepareReport(): Promise<void> {
  const cam = await Camera.requestCameraPermissionsAsync();
  // W przeglądarce bez kamerki zdjęcie wybiera się z dysku przyciskiem „Biblioteka”.
  if (!cam.granted && Platform.OS !== 'web') throw new ReportError('Zezwól aplikacji na użycie aparatu w ustawieniach telefonu.');
}

/** Wysyła zdjęcie z miejscem zdarzenia; zwraca numer zgłoszenia. */
export async function sendReport(submission: ReportSubmission): Promise<string> {
  try {
    const report = await submitReport(submission);
    return report.number;
  } catch (e) {
    throw new ReportError(e instanceof ApiError ? e.message : 'Nie udało się wysłać zgłoszenia. Spróbuj ponownie.');
  }
}
