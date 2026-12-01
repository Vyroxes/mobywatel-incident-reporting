import { apiUrl } from './config';

export type Category = 'WASTE' | 'WATER' | 'NATURE' | 'AIR' | 'ENERGY' | 'ROAD_DAMAGE' | 'FIRE';
export type ReportStatus =
  | 'RECEIVED' | 'PROCESSING' | 'DELEGATED' | 'ACCEPTED' | 'RESOLVED' | 'NEEDS_REVIEW' | 'EMERGENCY' | 'NOT_PUBLIC_ROAD' | 'REJECTED';
export type DelegationStatus = 'PENDING' | 'NO_ADDRESS' | 'SEND_FAILED' | 'SENT' | 'ACCEPTED' | 'REJECTED' | 'CLOSED';

export type Coords = { latitude: number; longitude: number };

export type Delegation = {
  id: string;
  institutionName: string;
  institutionKind: string;
  reason: string;
  status: DelegationStatus;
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
};

export type SubmittedReport = { id: string; number: string; status: ReportStatus; createdAt: string };

export class ApiError extends Error {}

async function call<T>(path: string, init: RequestInit = {}): Promise<T> {
  let res: Response;
  try {
    res = await fetch(`${apiUrl()}${path}`, init);
  } catch {
    throw new ApiError('Brak połączenia. Sprawdź internet i spróbuj ponownie.');
  }
  if (!res.ok) throw new ApiError('Nie udało się połączyć z systemem zgłoszeń. Spróbuj ponownie.');
  return res.json() as Promise<T>;
}

/** Zdjęcie i miejsce zdarzenia (`null`, gdy go nie znamy). Rodzaj sprawy i służbę ustala system. */
export async function submitReport(input: {
  photoBase64: string;
  coords: Coords | null;
  idempotencyKey: string;
}): Promise<SubmittedReport> {
  return call('/api/zgloszenia', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      lokalizacja: input.coords,
      zdjecie: input.photoBase64,
      idKlucz: input.idempotencyKey,
    }),
  });
}

export async function myReports(): Promise<ReportSummary[]> {
  const page = await call<{ items: ReportSummary[] }>('/api/zgloszenia/moje');
  return page.items;
}
