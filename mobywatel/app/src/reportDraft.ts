import { Platform } from 'react-native';
import { File, Paths } from 'expo-file-system';
import { del, get, set } from 'idb-keyval';
import { validCoords } from './coords';
import type { Photo } from './report';

export type ReportDraft = Photo & { idempotencyKey: string; submissionStarted: boolean; address?: string };

const KEY = 'environmental-report-draft-v1';
const draftFile = () => new File(Paths.document, KEY + '.json');
const temporaryFile = () => new File(Paths.document, KEY + '.tmp');

export async function readReportDraft(): Promise<ReportDraft | null> {
  let stored: Partial<ReportDraft> | null | undefined;
  if (Platform.OS === 'web') {
    stored = await get(KEY);
  } else {
    const file = draftFile();
    const source = file.exists ? file : temporaryFile();
    stored = source.exists ? JSON.parse(await source.text()) : null;
  }
  if (!stored) return null;
  if (typeof stored.base64 !== 'string' || !stored.base64 || typeof stored.idempotencyKey !== 'string'
    || !stored.idempotencyKey || typeof stored.submissionStarted !== 'boolean'
    || (stored.submissionStarted && !stored.coords)
    || (stored.coords !== null && !validCoords(stored.coords?.latitude ?? NaN, stored.coords?.longitude ?? NaN))
  ) throw new Error('Invalid report draft');
  return stored as ReportDraft;
}

export async function writeReportDraft(draft: ReportDraft | null): Promise<void> {
  if (Platform.OS === 'web') {
    if (draft) await set(KEY, draft);
    else await del(KEY);
    return;
  }

  const file = draftFile();
  const temporary = temporaryFile();
  if (!draft) {
    if (temporary.exists) temporary.delete();
    if (file.exists) file.delete();
    return;
  }
  try {
    await temporary.write(JSON.stringify(draft));
  } catch (error) {
    if (temporary.exists) temporary.delete();
    throw error;
  }
  await temporary.move(file, { overwrite: true });
}
