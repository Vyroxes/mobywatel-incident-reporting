import { useLanguage } from '../language';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { ActivityIndicator, Image, StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import Screen from '../components/Screen';
import MapPicker from '../components/MapPicker';
import StatusBadge from '../components/StatusBadge';
import { afterPhotoSource, ApiError, Delegation, Findings, PhotoSource, reportDetails, ReportDetails } from '../api';
import { formatCoords } from '../coords';
import { CATEGORY, DELEGATION_STATUS, DELIVERY_CHANNEL, formatDate, PROTECTED_AREA, REASON, REPORT_STATUS, reportTitle } from '../i18n';
import { createThemedStyles } from '../appearance';
import { radius } from '../theme';

const REFRESH_EVERY_MS = 2_000;

/** Podgląd zgłoszenia: status, instytucje, do których sprawa została przekazana, i zdjęcie „po”. */
export default function ReportDetailsScreen({ id, onBack }: { id: string; onBack: () => void }) {
  const { styles, colors } = useStyles();
  const { language, t } = useLanguage();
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
    <Screen title={t("Zgłoszenie")} onBack={onBack} largeTitle={false}>
      {!report && !error && <ActivityIndicator color={colors.text} style={styles.loading} />}
      {error && <Text style={styles.error}>{t(error)}</Text>}
      {report && (
        <>
          <View style={styles.card}>
            <Text style={styles.title}>{t(reportTitle(report))}</Text>
            <StatusBadge status={report.status} />
            <Text style={styles.text}>{t(REPORT_STATUS[report.status].description)}</Text>
            <Text style={styles.meta}>{report.number} · {t('wysłane')} {formatDate(report.createdAt, language)}</Text>
          </View>

          {report.hasAfterPhoto && afterPhoto && (
            <>
              <Text style={styles.section}>{t("Po interwencji")}</Text>
              <Image source={afterPhoto} style={styles.photo} onError={() => retryAfterPhoto.current?.()} />
            </>
          )}

          <Text style={styles.section}>{t('Historia statusów')}</Text>
          <View style={styles.card}>
            {(report.statusHistory ?? [{ status: report.status, at: report.updatedAt }]).map((event, index, history) => {
              const current = index === history.length - 1;
              return (
                <View key={index} style={styles.timelineRow}>
                  <View style={styles.timelineRail}>
                    {!current && <View style={styles.timelineLine} />}
                    <View style={[styles.timelineDot, current && styles.timelineCurrent]} />
                  </View>
                  <View style={[styles.timelineEntry, !current && styles.timelineSpacing]}>
                    <Text style={styles.institution}>{t(REPORT_STATUS[event.status].label)}</Text>
                    <Text style={styles.meta}>{new Date(event.at).toLocaleString(language)}</Text>
                    {current && <Text style={styles.currentLabel}>{t('Aktualny status')}</Text>}
                  </View>
                </View>
              );
            })}
          </View>

          {!!report.categoryHistory?.length && (
            <>
              <Text style={styles.section}>{t('Historia zmian kategorii')}</Text>
              <View style={[styles.card, styles.delegations]}>
                {report.categoryHistory.map((change, index) => (
                  <View key={index} style={styles.timelineEntry}>
                    <Text style={styles.institution}>
                      {t(change.previousCategory ? CATEGORY[change.previousCategory] : 'Nieustalona')} → {t(CATEGORY[change.category])}
                    </Text>
                    <Text style={styles.meta}>{new Date(change.at).toLocaleString(language)} · {change.institution}</Text>
                    <Text style={styles.text}>{change.reason}</Text>
                  </View>
                ))}
              </View>
            </>
          )}

          <Text style={styles.section}>{t("Gdzie przekazaliśmy sprawę")}</Text>
          {report.delegations.length === 0 ? (
            <View style={styles.card}>
              <Text style={styles.text}>
                {report.status === 'PROCESSING' || report.status === 'RECEIVED'
                  ? t('Ustalamy właściwą służbę…')
                  : t('Sprawa nie została przekazana do żadnej instytucji.')}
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
            rejected={report.status === 'REJECTED' || report.status === 'CANCELLED'}
          />

          <Text style={styles.section}>{t("Miejsce")}</Text>
          {/* Mapa w aplikacji, nie w nowym oknie przeglądarki. */}
          {place && (
            <View style={styles.card}>
              <View style={styles.map}>
                <MapPicker center={place} pin={place} />
              </View>
              <Text style={styles.text}>{report.address || t('Adres niedostępny')}</Text>
              <Text style={styles.meta}>{formatCoords(place)}</Text>
            </View>
          )}
        </>
      )}
    </Screen>
  );
}

function DelegationRow({ delegation }: { delegation: Delegation }) {
  const { styles, colors } = useStyles();
  const { language, t } = useLanguage();
  const channel = delegation.channel ? t(DELIVERY_CHANNEL[delegation.channel]) : null;
  return (
    <View style={styles.delegation}>
      <Ionicons name="business" size={22} color={colors.link} />
      <View style={styles.delegationContent}>
        <Text style={styles.institution}>{delegation.institutionName}</Text>
        {REASON[delegation.reason] && <Text style={styles.text}>{t(REASON[delegation.reason])}</Text>}
        <Text style={styles.meta}>
          {t(DELEGATION_STATUS[delegation.status])}
          {delegation.sentAt && ` · ${[t('wysłano'), channel, formatDate(delegation.sentAt, language)].filter(Boolean).join(' ')}`}
        </Text>
        {delegation.rejectionReason && <Text style={styles.meta}>{t(delegation.status === 'CANCELLED' ? 'Powód anulowania' : 'Odpowiedź')}: {delegation.rejectionReason}</Text>}
      </View>
    </View>
  );
}

type FindingsProps = { findings: Findings; elapsedMillis?: number; delegated: boolean; rejected: boolean };

/** Krótko, co system ustalił — żeby było widać, dlaczego ta służba. Odrzucone wyjaśnia sam opis statusu, bez zdania od AI. */
function FindingsCard({ findings, elapsedMillis, delegated, rejected }: FindingsProps) {
  const { styles } = useStyles();
  const { t } = useLanguage();
  const lines = [
    !rejected && findings.categorySource === 'AI' && findings.aiSummary && `${t('Na zdjęciu')}: ${findings.aiSummary}`,
    findings.municipality && `${t('Gmina')}: ${findings.municipality}${findings.county ? `, ${findings.county}` : ''}`,
    findings.forestOwnership === 'STATE_FOREST' &&
      `${t('Grunt Lasów Państwowych, nadleśnictwo')} ${findings.forestDistrict}${findings.forestRange ? `, ${t('leśnictwo')} ${findings.forestRange}` : ''}`,
    findings.forestOwnership === 'OTHER_FOREST' && t('Las poza Lasami Państwowymi'),
    findings.forestAddress && `${t('Adres leśny')}: ${findings.forestAddress}`,
    ...findings.protectedAreas.map((a) => `${t(PROTECTED_AREA[a.type] ?? 'obszar chroniony')}: ${a.name}`),
    elapsedMillis != null && `${t(delegated ? 'Od wysłania do przekazania' : 'Od wysłania do decyzji')}: ${(elapsedMillis / 1000).toFixed(1)} s`,
  ].filter(Boolean) as string[];
  if (lines.length === 0) return null;
  return (
    <>
      <Text style={styles.section}>{t("Co ustaliliśmy")}</Text>
      <View style={[styles.card, styles.findings]}>
        {lines.map((line) => <Text key={line} style={styles.text}>{line}</Text>)}
      </View>
    </>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  loading: { marginTop: 24 },
  card: { backgroundColor: colors.surface, borderRadius: radius.lg, padding: 14, gap: 6 },
  timelineRow: { flexDirection: 'row', gap: 12 },
  timelineRail: { width: 14, alignItems: 'center', paddingTop: 4 },
  timelineDot: { zIndex: 1, width: 10, height: 10, borderRadius: 5, backgroundColor: colors.textMuted },
  timelineCurrent: { backgroundColor: colors.link },
  timelineLine: { position: 'absolute', top: 9, bottom: -9, left: 6, width: 2, backgroundColor: colors.separator },
  timelineEntry: { flex: 1, gap: 2 },
  timelineSpacing: { paddingBottom: 14 },
  currentLabel: { color: colors.link, fontSize: 12, fontWeight: '700' },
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
  error: { color: colors.error, fontSize: 14, marginTop: 8 },
}));
