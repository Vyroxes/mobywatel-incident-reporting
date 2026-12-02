import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { ActivityIndicator, Image, StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import Screen from '../components/Screen';
import MapPicker from '../components/MapPicker';
import StatusBadge from '../components/StatusBadge';
import { afterPhotoSource, ApiError, Delegation, Findings, PhotoSource, reportDetails, ReportDetails } from '../api';
import { formatCoords } from '../coords';
import { DELEGATION_STATUS, DELIVERY_CHANNEL, formatDate, PROTECTED_AREA, REASON, REPORT_STATUS, reportTitle } from '../i18n';
import { colors, radius } from '../theme';

const REFRESH_EVERY_MS = 2_000;

/** Podgląd zgłoszenia: status, instytucje, do których sprawa została przekazana, i zdjęcie „po”. */
export default function ReportDetailsScreen({ id, onBack }: { id: string; onBack: () => void }) {
  const [report, setReport] = useState<ReportDetails | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [afterPhoto, setAfterPhoto] = useState<PhotoSource | null>(null);
  const retryAfterPhoto = useRef<(() => void) | null>(null);

  const load = useCallback(
    () =>
      reportDetails(id).then(
        (loaded) => {
          setReport(loaded);
          setError(null);
        },
        (e) => setError(e instanceof ApiError ? e.message : 'Nie udało się pobrać zgłoszenia.'),
      ),
    [id],
  );

  useEffect(() => {
    load();
    const timer = setInterval(load, REFRESH_EVERY_MS);
    return () => clearInterval(timer);
  }, [load]);

  // Ten sam obiekt między odświeżeniami (co 2 s), żeby mapa nie wracała na środek, gdy ktoś ją przesunie.
  const latitude = report?.latitude;
  const longitude = report?.longitude;
  const place = useMemo(
    () => (latitude != null && longitude != null ? { latitude, longitude } : null),
    [latitude, longitude],
  );

  // Zdjęcie „po” pobieramy dopiero, gdy służba je dodała (także gdy stanie się to w trakcie oglądania).
  const hasAfterPhoto = report?.hasAfterPhoto ?? false;
  useEffect(() => {
    if (!hasAfterPhoto) return;
    const controller = new AbortController();
    let source: PhotoSource | null = null;
    let timer: ReturnType<typeof setTimeout>;

    function release(photo: PhotoSource | null) {
      if (photo?.uri.startsWith('blob:')) URL.revokeObjectURL(photo.uri);
    }

    function retry() {
      if (controller.signal.aborted) return;
      release(source);
      source = null;
      setAfterPhoto(null);
      clearTimeout(timer);
      timer = setTimeout(loadPhoto, REFRESH_EVERY_MS);
    }

    async function loadPhoto() {
      try {
        const loaded = await afterPhotoSource(id, controller.signal);
        if (controller.signal.aborted) {
          release(loaded);
          return;
        }
        source = loaded;
        setAfterPhoto(loaded);
      } catch {
        retry();
      }
    }

    retryAfterPhoto.current = retry;
    void loadPhoto();
    return () => {
      controller.abort();
      clearTimeout(timer);
      retryAfterPhoto.current = null;
      release(source);
    };
  }, [id, hasAfterPhoto]);

  return (
    <Screen title="Zgłoszenie" onBack={onBack}>
      {!report && !error && <ActivityIndicator color={colors.text} style={styles.loading} />}
      {error && <Text style={styles.error}>{error}</Text>}
      {report && (
        <>
          <View style={styles.card}>
            <Text style={styles.title}>{reportTitle(report)}</Text>
            <StatusBadge status={report.status} />
            <Text style={styles.text}>{REPORT_STATUS[report.status].description}</Text>
            <Text style={styles.meta}>{report.number} · wysłane {formatDate(report.createdAt)}</Text>
          </View>

          {report.hasAfterPhoto && afterPhoto && (
            <>
              <Text style={styles.section}>Po interwencji</Text>
              <Image source={afterPhoto} style={styles.photo} onError={() => retryAfterPhoto.current?.()} />
            </>
          )}

          <Text style={styles.section}>Gdzie przekazaliśmy sprawę</Text>
          {report.delegations.length === 0 ? (
            <View style={styles.card}>
              <Text style={styles.text}>
                {report.status === 'PROCESSING' || report.status === 'RECEIVED'
                  ? 'Ustalamy właściwą służbę…'
                  : 'Sprawa nie została przekazana do żadnej instytucji.'}
              </Text>
            </View>
          ) : (
            <View style={[styles.card, styles.delegations]}>
              {report.delegations.map((d) => <DelegationRow key={d.id} delegation={d} />)}
            </View>
          )}

          <FindingsCard
            findings={report.findings}
            elapsedMillis={report.decision?.elapsedMillis}
            delegated={report.delegations.length > 0}
            rejected={report.status === 'REJECTED'}
          />

          <Text style={styles.section}>Miejsce</Text>
          {/* Mapa w aplikacji, nie w nowym oknie przeglądarki. */}
          {place && (
            <View style={styles.card}>
              <View style={styles.map}>
                <MapPicker center={place} pin={place} />
              </View>
              <Text style={styles.meta}>{formatCoords(place)}</Text>
            </View>
          )}
        </>
      )}
    </Screen>
  );
}

function DelegationRow({ delegation }: { delegation: Delegation }) {
  return (
    <View style={styles.delegation}>
      <Ionicons name="business" size={22} color={colors.link} />
      <View style={styles.delegationContent}>
        <Text style={styles.institution}>{delegation.institutionName}</Text>
        {REASON[delegation.reason] && <Text style={styles.text}>{REASON[delegation.reason]}</Text>}
        <Text style={styles.meta}>
          {DELEGATION_STATUS[delegation.status]}
          {delegation.sentAt ? ` · wysłano ${sentVia(delegation)}${formatDate(delegation.sentAt)}` : ''}
        </Text>
        {delegation.rejectionReason && <Text style={styles.meta}>Odpowiedź: {delegation.rejectionReason}</Text>}
      </View>
    </View>
  );
}

function sentVia(delegation: Delegation) {
  return delegation.channel ? `${DELIVERY_CHANNEL[delegation.channel]} ` : '';
}

type FindingsProps = { findings: Findings; elapsedMillis?: number; delegated: boolean; rejected: boolean };

/** Krótko, co system ustalił — żeby było widać, dlaczego ta służba. Odrzucone wyjaśnia sam opis statusu, bez zdania od AI. */
function FindingsCard({ findings, elapsedMillis, delegated, rejected }: FindingsProps) {
  const lines = [
    !rejected && findings.categorySource === 'AI' && findings.aiSummary && `Na zdjęciu: ${findings.aiSummary}`,
    findings.municipality && `Gmina: ${findings.municipality}${findings.county ? `, ${findings.county}` : ''}`,
    findings.forestOwnership === 'STATE_FOREST' &&
      `Grunt Lasów Państwowych, nadleśnictwo ${findings.forestDistrict}${findings.forestRange ? `, leśnictwo ${findings.forestRange}` : ''}`,
    findings.forestOwnership === 'OTHER_FOREST' && 'Las poza Lasami Państwowymi',
    findings.forestAddress && `Adres leśny: ${findings.forestAddress}`,
    ...findings.protectedAreas.map((a) => `${PROTECTED_AREA[a.type] ?? 'obszar chroniony'}: ${a.name}`),
    elapsedMillis != null && `Od wysłania do ${delegated ? 'przekazania' : 'decyzji'}: ${(elapsedMillis / 1000).toFixed(1)} s`,
  ].filter(Boolean) as string[];
  if (lines.length === 0) return null;
  return (
    <>
      <Text style={styles.section}>Co ustaliliśmy</Text>
      <View style={[styles.card, styles.findings]}>
        {lines.map((line) => <Text key={line} style={styles.text}>{line}</Text>)}
      </View>
    </>
  );
}

const styles = StyleSheet.create({
  loading: { marginTop: 24 },
  card: { backgroundColor: colors.surface, borderRadius: radius.lg, padding: 14, gap: 6 },
  delegations: { gap: 14 },
  delegation: { flexDirection: 'row', gap: 10 },
  delegationContent: { flex: 1, gap: 2 },
  findings: { gap: 4 },
  title: { color: colors.text, fontSize: 20, fontWeight: '800' },
  text: { color: colors.text, fontSize: 14 },
  meta: { color: colors.textMuted, fontSize: 12, marginTop: 2 },
  map: { height: 200, borderRadius: radius.md, overflow: 'hidden', backgroundColor: colors.surfaceHigh },
  section: { color: colors.text, fontSize: 17, fontWeight: '800', marginTop: 20, marginBottom: 8 },
  institution: { color: colors.text, fontSize: 15, fontWeight: '700' },
  photo: { width: '100%', aspectRatio: 4 / 3, borderRadius: radius.md, backgroundColor: colors.surfaceHigh },
  error: { color: '#FF8A8A', fontSize: 14, marginTop: 8 },
});
