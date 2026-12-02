import { useLanguage } from '../language';
import { useCallback, useEffect, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import Screen from '../components/Screen';
import ServiceIcon from '../components/ServiceIcon';
import StatusBadge from '../components/StatusBadge';
import { ApiError, Category, myReports, ReportSummary } from '../api';
import { formatDate, REPORT_STATUS, reportTitle } from '../i18n';
import { IconName, VIOLATION_ICON } from '../services';
import { createThemedStyles } from '../appearance';
import { radius } from '../theme';

const REFRESH_EVERY_MS = 2_000;

type Props = {
  refreshKey: number;
  onBack: () => void;
  onReport: () => void;
  hasDraft: boolean;
  draftBusy: boolean;
  draftError: string | null;
  onDiscardDraft: () => void;
  onOpen: (id: string) => void;
};

/** „Naruszenie środowiskowe”: jeden przycisk otwiera aparat (zdjęcie → wysyłka); niżej „Moje zgłoszenia” ze statusami. */
export default function ViolationScreen({ refreshKey, onBack, onReport, hasDraft, draftBusy, draftError, onDiscardDraft, onOpen }: Props) {
  const { styles, colors } = useStyles();
  const { t } = useLanguage();
  const [reports, setReports] = useState<ReportSummary[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [refreshing, setRefreshing] = useState(false);

  const load = useCallback(
    () =>
      myReports().then(
        (loaded) => {
          setReports(loaded);
          setError(null);
        },
        (e) => setError(e instanceof ApiError ? e.message : 'Nie udało się pobrać zgłoszeń.'),
      ),
    [],
  );

  useEffect(() => {
    load();
    const timer = setInterval(load, REFRESH_EVERY_MS);
    return () => clearInterval(timer);
  }, [load, refreshKey]);

  async function refresh() {
    setRefreshing(true);
    await load();
    setRefreshing(false);
  }

  return (
    <Screen
      title={t("Naruszenie środowiskowe")}
      backLabel={t("Usługi")}
      onBack={onBack}
      largeTitle={false}
      refreshing={refreshing}
      onRefresh={refresh}
    >
      <View style={styles.hero}>
        <ServiceIcon icon={VIOLATION_ICON} size={32} background={colors.hero} />
      </View>
      <Text style={styles.title}>{t("Zgłoś zdarzenie, które szkodzi środowisku")}</Text>
      <Text style={styles.lead}>{t("Twoje zgłoszenie przekażemy właściwej służbie.")}</Text>

      <Pressable onPress={onReport} disabled={draftBusy}
        style={({ pressed }) => [styles.button, (pressed || draftBusy) && styles.pressed]}
        accessibilityRole="button" accessibilityState={{ disabled: draftBusy }}>
        <Ionicons name="camera" size={22} color={colors.onPrimary} />
        <Text style={styles.buttonText}>{t(hasDraft ? 'Kontynuuj zgłoszenie' : 'Zgłoś naruszenie')}</Text>
      </Pressable>
      {hasDraft ? (
        <Pressable onPress={onDiscardDraft} disabled={draftBusy} style={styles.discard}
          accessibilityRole="button" accessibilityState={{ disabled: draftBusy }}>
          <Text style={styles.error}>{t('Usuń szkic')}</Text>
        </Pressable>
      ) : <Text style={styles.hint}>{t("Zrób zdjęcie. Rodzaj naruszenia i właściwą służbę ustalimy za Ciebie.")}</Text>}
      {draftError && <Text accessibilityRole="alert" style={styles.error}>{t(draftError)}</Text>}

      {reports && reports.length > 0 && (
        <>
          <Text style={styles.section}>{t("Moje zgłoszenia")}</Text>
          <View style={styles.card}>
            {reports.map((r, i) => (
              <ReportRow key={r.id} report={r} last={i === reports.length - 1} onPress={() => onOpen(r.id)} />
            ))}
          </View>
        </>
      )}
      {error && <Text style={styles.error}>{t(error)}</Text>}
    </Screen>
  );
}

const CATEGORY_ICON: Record<Category, IconName> = {
  WASTE: 'trash',
  WATER: 'water',
  NATURE: 'leaf',
  AIR: 'cloud',
  ENERGY: 'flash',
  ROAD_DAMAGE: 'car',
  FIRE: 'flame',
};

const rowIcon = (report: ReportSummary): IconName =>
  report.status === 'REJECTED' ? 'close-circle-outline' : report.category ? CATEGORY_ICON[report.category] : 'hourglass';

function ReportRow({ report, last, onPress }: { report: ReportSummary; last: boolean; onPress: () => void }) {
  const { styles, colors } = useStyles();
  const { language, t } = useLanguage();
  return (
    <Pressable
      onPress={onPress}
      style={({ pressed }) => [styles.row, !last && styles.rowBorder, pressed && styles.pressed]}
      accessibilityRole="button"
    >
      <View style={styles.thumb}>
        <Ionicons name={rowIcon(report)} size={28} color={colors.text} />
      </View>
      <View style={styles.rowContent}>
        <Text style={styles.rowTitle}>{t(reportTitle(report))}</Text>
        <StatusBadge status={report.status} />
        <Text style={styles.rowMeta} numberOfLines={1}>
          {report.mainDelegation?.institutionName ?? t(REPORT_STATUS[report.status].description)}
        </Text>
        <Text style={styles.rowMeta}>{report.number} · {formatDate(report.createdAt, language)}</Text>
      </View>
      <Ionicons name="chevron-forward" size={17} color={colors.chevron} />
    </Pressable>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  hero: {
    width: 56, height: 56, borderRadius: 28, backgroundColor: colors.hero,
    alignItems: 'center', justifyContent: 'center', marginTop: 8, marginLeft: 4,
  },
  title: { color: colors.text, fontSize: 30, lineHeight: 36, fontWeight: '700', marginTop: 20, marginHorizontal: 4 },
  lead: { color: colors.textSecondary, fontSize: 15, lineHeight: 20, marginTop: 6, marginHorizontal: 4 },
  section: { color: colors.text, fontSize: 16, fontWeight: '600', marginTop: 24, marginBottom: 12, marginHorizontal: 4 },
  button: {
    flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 10, minHeight: 54,
    backgroundColor: colors.primary, borderRadius: 14, marginTop: 28, marginHorizontal: 4,
  },
  buttonText: { color: colors.onPrimary, fontSize: 17, fontWeight: '700' },
  hint: { color: colors.textMuted, fontSize: 13, textAlign: 'center', marginTop: 10, marginHorizontal: 4 },
  discard: { alignSelf: 'center', paddingHorizontal: 16, paddingBottom: 8 },
  card: { backgroundColor: colors.surface, borderRadius: radius.lg, overflow: 'hidden' },
  row: { flexDirection: 'row', alignItems: 'center', gap: 12, padding: 12 },
  rowBorder: { borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: colors.separator },
  rowContent: { flex: 1, gap: 4 },
  pressed: { opacity: 0.75 },
  thumb: { width: 56, height: 56, borderRadius: 10, backgroundColor: colors.surfaceHigh, alignItems: 'center', justifyContent: 'center' },
  rowTitle: { color: colors.text, fontSize: 16, fontWeight: '700' },
  rowMeta: { color: colors.textMuted, fontSize: 12 },
  error: { color: colors.error, fontSize: 14, marginTop: 16, marginHorizontal: 4 },
}));
