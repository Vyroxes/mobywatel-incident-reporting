import { Platform } from 'react-native';
import { apiUrl } from './config';
import type { Coords } from './coords';
import { reporterKey } from './reporter';

export type Category = 'WASTE' | 'WATER' | 'NATURE' | 'AIR' | 'ENERGY' | 'ROAD_DAMAGE';
export type ReportStatus =
  | 'RECEIVED' | 'PROCESSING' | 'DELEGATED' | 'ACCEPTED' | 'RESOLVED' | 'NEEDS_REVIEW' | 'NOT_PUBLIC_ROAD' | 'REJECTED' | 'CANCELLED';
export type DelegationStatus = 'PENDING' | 'NO_ADDRESS' | 'SEND_FAILED' | 'SENT' | 'ACCEPTED' | 'REJECTED' | 'TRANSFERRED' | 'CLOSED' | 'CANCELLED';
export type DeliveryChannel = 'E_DELIVERY' | 'EMAIL';

export type Delegation = {
  id: string;
  institutionName: string;
  institutionKind: string;
  reason: string;
  status: DelegationStatus;
  channel: DeliveryChannel | null;
  sentAt: string | null;
  respondedAt: string | null;
  rejectionReason: string | null;
};

export type ReportSummary = {
  id: string;
  number: string;
  category: Category | null;
  status: ReportStatus;
  latitude: number;
  longitude: number;
  createdAt: string;
  updatedAt: string;
  hasAfterPhoto: boolean;
  mainDelegation: Delegation | null;
};

export type Findings = {
  municipality: string | null;
  county: string | null;
  forestOwnership: string | null;
  forestDistrict: string | null;
  forestRange: string | null;
  forestAddress: string | null;
  protectedAreas: { type: string; name: string }[];
  categorySource: string | null;
  aiSummary: string | null;
};

export type Decision = {
  outcome: string;
  reason: string;
  legalBasis: string | null;
  elapsedMillis: number;
  decidedAt: string;
};

export type ReportDetails = Omit<ReportSummary, 'mainDelegation'> & {
  decision: Decision | null;
  delegations: Delegation[];
  findings: Findings;
  address?: string | null;
  categoryHistory?: { previousCategory: Category | null; category: Category; institution: string; reason: string; at: string }[];
  statusHistory?: { status: ReportStatus; at: string }[];
};

export type SubmittedReport = { id: string; number: string; status: ReportStatus; createdAt: string };

export type PhotoSource = { uri: string; headers?: Record<string, string> };

export class ApiError extends Error {}

const NGROK_HEADER = { 'ngrok-skip-browser-warning': 'true' };

/** Nagłówek X-Reporter-Key zastępuje w makiecie sesję zalogowanego użytkownika mObywatela. */
async function headers(extra: Record<string, string> = {}): Promise<Record<string, string>> {
  return { ...NGROK_HEADER, 'X-Reporter-Key': await reporterKey(), ...extra };
}

async function call<T>(path: string, init: RequestInit = {}): Promise<T> {
  let res: Response;
  try {
    res = await fetch(`${apiUrl()}${path}`, init);
  } catch {
    throw new ApiError('Brak połączenia. Sprawdź internet i spróbuj ponownie.');
  }
  if (res.status === 429) throw new ApiError('Za dużo zgłoszeń z tego konta. Spróbuj później.');
  if (!res.ok) throw new ApiError('Nie udało się połączyć z systemem zgłoszeń. Spróbuj ponownie.');
  return res.json() as Promise<T>;
}

/** Zdjęcie i miejsce zdarzenia. Rodzaj sprawy i służbę ustala system. */
export async function submitReport(input: {
  photoBase64: string;
  coords: Coords;
  idempotencyKey: string;
  address?: string;
}): Promise<SubmittedReport> {
  return call('/api/zgloszenia', {
    method: 'POST',
    headers: await headers({ 'Content-Type': 'application/json' }),
    body: JSON.stringify({
      lokalizacja: { ...input.coords, address: input.address },
      zdjecie: input.photoBase64,
      idKlucz: input.idempotencyKey,
    }),
  });
}

export async function myReports(): Promise<ReportSummary[]> {
  const request = { headers: await headers() };
  const reports = new Map<string, ReportSummary>();
  let pageNumber = 0;
  let page: { items: ReportSummary[]; size: number; total: number };
  do {
    page = await call(`/api/zgloszenia/moje?page=${pageNumber}`, request);
    for (const report of page.items) {
      if (!reports.has(report.id)) reports.set(report.id, report);
    }
    pageNumber++;
  } while (page.items.length === page.size && pageNumber * page.size < page.total);
  return [...reports.values()];
}

export async function reportDetails(id: string): Promise<ReportDetails> {
  return call<ReportDetails>(`/api/zgloszenia/${encodeURIComponent(id)}`, { headers: await headers() });
}

/**
 * Zdjęcie „po” od służby, która zamknęła sprawę.
 * W przeglądarce <Image> nie wysyła nagłówków (bez X-Reporter-Key makieta odpowiada 401),
 * więc tam zdjęcie pobieramy sami i podajemy jako blob.
 */
export async function afterPhotoSource(id: string, signal?: AbortSignal): Promise<PhotoSource> {
  const uri = `${apiUrl()}/api/zgloszenia/${encodeURIComponent(id)}/zdjecie-po`;
  if (Platform.OS !== 'web') return { uri, headers: await headers() };
  const res = await fetch(uri, { headers: await headers(), signal });
  if (!res.ok) throw new ApiError('Nie udało się pobrać zdjęcia „po”.');
  return { uri: URL.createObjectURL(await res.blob()) };
}
