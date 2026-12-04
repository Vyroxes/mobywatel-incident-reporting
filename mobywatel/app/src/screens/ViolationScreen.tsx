import { useLanguage } from '../language';
import { useCallback, useEffect, useState } from 'react';
import { Pressable, StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import Screen from '../components/Screen';
import ServiceIcon from '../components/ServiceIcon';
import StatusBadge from '../components/StatusBadge';
import { ApiError, Category, myReports, ReportStatus, ReportSummary } from '../api';
import { CATEGORY, formatDate, REPORT_STATUS, reportTitle } from '../i18n';
import { IconName, VIOLATION_ICON } from '../services';
import { createThemedStyles } from '../appearance';
import { radius } from '../theme';

const REFRESH_EVERY_MS = 2_000;

const SORT_LABELS = { date: 'Data zgłoszenia', category: 'Kategoria', status: 'Status', authority: 'Urząd' } as const;
type SortBy = keyof typeof SORT_LABELS;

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
  const { language, t } = useLanguage();
  const [sortBy, setSortBy] = useState<SortBy>('date');
  const [ascending, setAscending] = useState(false);
  const [categories, setCategories] = useState<Category[]>([]);
  const [statuses, setStatuses] = useState<ReportStatus[]>([]);
  const [selectedAuthorities, setSelectedAuthorities] = useState<string[]>([]);
  const [controlsOpen, setControlsOpen] = useState(false);
  const [openChoice, setOpenChoice] = useState<SortBy | 'sort' | null>(null);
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

  const compareText = new Intl.Collator(language).compare;
  const allReports = reports ?? [];
  const authorities = [...new Set(allReports.flatMap((report) =>
    report.mainDelegation ? [report.mainDelegation.institutionName] : [],
  ))].sort(compareText);
  const visibleReports = allReports.filter((report) =>
    (!categories.length || (report.category != null && categories.includes(report.category))) &&
    (!statuses.length || statuses.includes(report.status)) &&
    (!selectedAuthorities.length || (report.mainDelegation != null &&
      selectedAuthorities.includes(report.mainDelegation.institutionName))),
  ).sort((left, right) => {
    const newestFirst = Date.parse(right.createdAt) - Date.parse(left.createdAt) || left.id.localeCompare(right.id);
    if (sortBy === 'date') return ascending ? -newestFirst : newestFirst;
    const value = (report: ReportSummary) => {
      if (sortBy === 'status') return t(REPORT_STATUS[report.status].label);
      if (sortBy === 'category') return report.category ? t(CATEGORY[report.category]) : null;
      return report.mainDelegation?.institutionName ?? null;
    };
    const leftValue = value(left);
    const rightValue = value(right);
    if (leftValue == null || rightValue == null) return leftValue === rightValue ? newestFirst : leftValue == null ? 1 : -1;
    return compareText(leftValue, rightValue) * (ascending ? 1 : -1) || newestFirst;
  });

  function resetFilters() {
    setCategories([]);
    setStatuses([]);
    setSelectedAuthorities([]);
    setOpenChoice(null);
  }

  return (
    <Screen
      title={t("Naruszenie środowiskowe")}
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
          <Pressable onPress={() => setControlsOpen(!controlsOpen)} style={[styles.choiceRow, styles.controlsToggle]}
            accessibilityRole="button" accessibilityState={{ expanded: controlsOpen }}>
            <Ionicons name="options-outline" size={20} color={colors.link} />
            <Text style={styles.choiceLabel}>{t('Sortowanie i filtry')}</Text>
            <Ionicons name={controlsOpen ? 'chevron-up' : 'chevron-down'} size={16} color={colors.link} />
          </Pressable>
          {controlsOpen && (
            <View style={[styles.card, styles.controls]}>
              <Choice label={t('Sortuj według')} value={sortBy} options={(Object.keys(SORT_LABELS) as SortBy[])
                .map((key) => ({ value: key, label: t(SORT_LABELS[key]) }))}
                open={openChoice === 'sort'} onToggle={() => setOpenChoice(openChoice === 'sort' ? null : 'sort')}
                onSelect={(value) => { setSortBy(value); setAscending(value !== 'date'); setOpenChoice(null); }} />
              <Pressable style={styles.choiceRow} onPress={() => setAscending(!ascending)} accessibilityRole="button">
                <Text style={styles.choiceLabel}>{t('Kolejność')}</Text>
                <Text style={styles.choiceValue}>{sortBy === 'date' ? t(ascending ? 'Najstarsze' : 'Najnowsze') : ascending ? 'A–Z' : 'Z–A'}</Text>
                <Ionicons name={ascending ? 'arrow-up' : 'arrow-down'} size={16} color={colors.link} />
              </Pressable>
              <Choice label={t('Kategoria')} value={categories} options={(Object.keys(CATEGORY) as Category[])
                .map((key) => ({ value: key, label: t(CATEGORY[key]) }))}
                open={openChoice === 'category'} onToggle={() => setOpenChoice(openChoice === 'category' ? null : 'category')}
                onSelect={(value) => setCategories((current) => toggleSelection(current, value))} />
              <Choice label={t('Status')} value={statuses} options={(Object.keys(REPORT_STATUS) as ReportStatus[])
                .map((key) => ({ value: key, label: t(REPORT_STATUS[key].label) }))}
                open={openChoice === 'status'} onToggle={() => setOpenChoice(openChoice === 'status' ? null : 'status')}
                onSelect={(value) => setStatuses((current) => toggleSelection(current, value))} />
              <Choice label={t('Urząd')} value={selectedAuthorities}
                options={[...new Set([...authorities, ...selectedAuthorities])].map((name) => ({ value: name, label: name }))}
                open={openChoice === 'authority'} onToggle={() => setOpenChoice(openChoice === 'authority' ? null : 'authority')}
                onSelect={(value) => setSelectedAuthorities((current) => toggleSelection(current, value))} />
              {(categories.length > 0 || statuses.length > 0 || selectedAuthorities.length > 0) ? (
                <Pressable onPress={resetFilters} style={styles.choiceRow} accessibilityRole="button">
                  <Text style={styles.choiceValue}>{t('Wyczyść filtry')}</Text>
                </Pressable>
              ) : null}
            </View>
          )}
          {visibleReports.length ? (
            <View style={styles.card}>
              {visibleReports.map((r, i) => (
                <ReportRow key={r.id} report={r} last={i === visibleReports.length - 1} onPress={() => onOpen(r.id)} />
              ))}
            </View>
          ) : <Text style={styles.noMatches}>{t('Brak zgłoszeń pasujących do filtrów.')}</Text>}
        </>
      )}
      {error && <Text style={styles.error}>{t(error)}</Text>}
    </Screen>
  );
}

function toggleSelection<T>(values: T[], value: T): T[] {
  return values.includes(value) ? values.filter((item) => item !== value) : [...values, value];
}

function Choice<T extends string>({ label, value, options, open, onToggle, onSelect }: {
  label: string;
  value: T | T[];
  options: { value: T; label: string }[];
  open: boolean;
  onToggle: () => void;
  onSelect: (value: T) => void;
}) {
  const { styles, colors } = useStyles();
  const { t } = useLanguage();
  const multiple = Array.isArray(value);
  const selected = options.filter((option) => multiple ? value.includes(option.value) : value === option.value);
  const summary = selected.length ? selected.map((option) => option.label).join(', ') : t('Wszystkie');
  return (
    <View>
      <Pressable style={styles.choiceRow} onPress={onToggle} accessibilityRole="button" accessibilityState={{ expanded: open }}>
        <Text style={styles.choiceLabel}>{label}</Text>
        <Text style={styles.choiceValue} numberOfLines={1}>{summary}</Text>
        <Ionicons name={open ? 'chevron-up' : 'chevron-down'} size={16} color={colors.link} />
      </Pressable>
      {open && options.map((option) => {
        const checked = multiple ? value.includes(option.value) : value === option.value;
        return (
          <Pressable key={option.value} style={styles.choiceOption} onPress={() => onSelect(option.value)}
            accessibilityRole={multiple ? 'checkbox' : 'radio'} accessibilityState={{ checked }}>
            <Text style={styles.choiceLabel}>{option.label}</Text>
            {multiple ? <Ionicons name={checked ? 'checkbox' : 'square-outline'} size={18} color={colors.link} />
              : checked && <Ionicons name="checkmark" size={18} color={colors.link} />}
          </Pressable>
        );
      })}
    </View>
  );
}

const CATEGORY_ICON: Record<Category, IconName> = {
  WASTE: 'trash',
  WATER: 'water',
  NATURE: 'leaf',
  AIR: 'cloud',
  ENERGY: 'flash',
  ROAD_DAMAGE: 'car',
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
  title: { color: colors.text, fontSize: 30, lineHeight: 36, fontWeight: '700', marginTop: 20, marginHorizontal: 0 },
  lead: { color: colors.textSecondary, fontSize: 15, lineHeight: 20, marginTop: 6, marginHorizontal: 0 },
  section: { color: colors.text, fontSize: 16, fontWeight: '600', marginTop: 24, marginBottom: 12, marginHorizontal: 0 },
  button: {
    flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 10, minHeight: 54,
    backgroundColor: colors.primary, borderRadius: 14, marginTop: 18,
  },
  buttonText: { color: colors.onPrimary, fontSize: 17, fontWeight: '700' },
  hint: { color: colors.textMuted, fontSize: 13, textAlign: 'center', marginTop: 10, marginHorizontal: 0 },
  discard: { alignSelf: 'center', paddingHorizontal: 16, paddingBottom: 8 },
  card: { backgroundColor: colors.surface, borderRadius: radius.lg, overflow: 'hidden' },
  controls: { marginBottom: 8, paddingVertical: 4 },
  controlsToggle: { paddingHorizontal: 0, marginHorizontal: 0 },
  choiceRow: { minHeight: 44, flexDirection: 'row', alignItems: 'center', gap: 8, paddingHorizontal: 10, paddingVertical: 6 },
  choiceLabel: { flex: 1, color: colors.text, fontSize: 14, fontWeight: '600' },
  choiceValue: { maxWidth: '60%', color: colors.link, fontSize: 14, textAlign: 'right' },
  choiceOption: { minHeight: 44, flexDirection: 'row', alignItems: 'center', gap: 8, paddingHorizontal: 18, backgroundColor: colors.surfaceHigh },
  noMatches: { color: colors.textMuted, fontSize: 14, padding: 12 },
  row: { flexDirection: 'row', alignItems: 'center', gap: 12, padding: 12 },
  rowBorder: { borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: colors.separator },
  rowContent: { flex: 1, gap: 4 },
  pressed: { opacity: 0.75 },
  thumb: { width: 56, height: 56, borderRadius: 10, backgroundColor: colors.surfaceHigh, alignItems: 'center', justifyContent: 'center' },
  rowTitle: { color: colors.text, fontSize: 16, fontWeight: '700' },
  rowMeta: { color: colors.textMuted, fontSize: 12 },
  error: { color: colors.error, fontSize: 14, marginTop: 16, marginHorizontal: 0 },
}));
