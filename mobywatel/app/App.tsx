import { useEffect, useRef, useState } from 'react';
import { BackHandler, StyleSheet, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { PhoneHomeIndicator, PhoneStatus } from './src/components/PhoneSystemBars';
import { MockupWatermark } from './src/components/Mockup';
import { LanguageProvider } from './src/language';
import CameraModal from './src/components/CameraModal';
import LocationPicker from './src/components/LocationPicker';
import ReportPreview from './src/components/ReportPreview';
import ReportStatus, { ReportState } from './src/components/ReportStatus';
import TabBar, { Tab } from './src/components/TabBar';
import { DocumentsScreen, MoreScreen, PreferenceScreen, QrScreen, SearchScreen, ServicesScreen, type Preference } from './src/screens/Screens';
import ReportDetailsScreen from './src/screens/ReportDetailsScreen';
import ViolationScreen from './src/screens/ViolationScreen';
import { newReportDraft, Photo, prepareReport, ReportError, ReportSubmission, sendReport } from './src/report';
import { readReportDraft, writeReportDraft, type ReportDraft } from './src/reportDraft';
import { Service, VIOLATION_ID } from './src/services';
import { createThemedStyles, AppearanceProvider } from './src/appearance';

/** Ekran nałożony na zakładki: „Naruszenie środowiskowe” (przycisk zgłoszenia + moje zgłoszenia) albo podgląd jednego zgłoszenia. */
type Overlay = { kind: 'none' } | { kind: 'violation' } | { kind: 'details'; id: string };

const errorMessage = (e: unknown) => (e instanceof ReportError ? e.message : 'Wystąpił nieoczekiwany błąd. Spróbuj ponownie.');

export default function App() {
  return (
    <LanguageProvider>
      <AppearanceProvider><AppContent /></AppearanceProvider>
    </LanguageProvider>
  );
}

function AppContent() {
  const { styles, scheme } = useStyles();
  const [tab, setTab] = useState<Tab>('dokumenty');
  const [overlay, setOverlay] = useState<Overlay>({ kind: 'none' });
  const [preference, setPreference] = useState<Preference | null>(null);
  const [searchActive, setSearchActive] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [cameraOpen, setCameraOpen] = useState(false);
  const [report, setReport] = useState<ReportState>({ kind: 'idle' });
  const pendingSubmission = useRef<ReportSubmission | null>(null);
  const sending = useRef(false);
  const [refreshKey, setRefreshKey] = useState(0);
  const [draft, setDraft] = useState<ReportDraft | null>(null);
  const [draftOpen, setDraftOpen] = useState(false);
  const [editingLocation, setEditingLocation] = useState(false);
  const [draftBusy, setDraftBusy] = useState(true);
  const [draftError, setDraftError] = useState<string | null>(null);
  const draftOperation = useRef(false);

  useEffect(() => {
    let active = true;
    readReportDraft()
      .then((stored) => { if (active) setDraft(stored); })
      .catch(() => { if (active) setDraftError('Nie udało się odczytać szkicu.'); })
      .finally(() => { if (active) setDraftBusy(false); });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    const sub = BackHandler.addEventListener('hardwareBackPress', () => {
      if (editingLocation) return setEditingLocation(false), true;
      if (draftOpen) return setDraftOpen(false), true;
      if (overlay.kind === 'details') return setOverlay({ kind: 'violation' }), true;
      if (overlay.kind === 'violation') return setOverlay({ kind: 'none' }), true;
      if (preference) return setPreference(null), true;
      if (searchActive) {
        setSearchActive(false);
        setSearchQuery('');
        return true;
      }
      if (tab === 'dokumenty') return false;
      setTab('dokumenty');
      return true;
    });
    return () => sub.remove();
  }, [tab, overlay, draftOpen, editingLocation, preference, searchActive]);

  function onService(s: Service) {
    if (s.id !== VIOLATION_ID) return;
    setOverlay({ kind: 'violation' });
  }

  async function onNewReport() {
    if (draftBusy || draftOperation.current) return;
    if (draft) {
      setEditingLocation(false);
      setDraftOpen(true);
      return;
    }
    try {
      await prepareReport();
      setCameraOpen(true);
    } catch (e) {
      setReport({ kind: 'error', message: errorMessage(e) });
    }
  }

  async function persistDraft(next: ReportDraft | null): Promise<boolean> {
    if (draftOperation.current) return false;
    draftOperation.current = true;
    setDraftBusy(true);
    setDraftError(null);
    try {
      await writeReportDraft(next);
      setDraft(next);
      return true;
    } catch {
      setDraftError(next ? 'Nie udało się zapisać szkicu.' : 'Nie udało się usunąć szkicu.');
      return false;
    } finally {
      draftOperation.current = false;
      setDraftBusy(false);
    }
  }

  function onPhoto(photo: Photo) {
    setCameraOpen(false);
    if (draft) {
      if (!draft.submissionStarted) void persistDraft({ ...draft, base64: photo.base64, coords: draft.coords ?? photo.coords });
      return;
    }
    try {
      const next = newReportDraft(photo);
      setDraft(next);
      setDraftOpen(true);
      setEditingLocation(!photo.coords);
      void persistDraft(next);
    } catch (e) {
      setReport({ kind: 'error', message: errorMessage(e) });
    }
  }

  async function sendDraft() {
    if (!draft?.coords || draftBusy || pendingSubmission.current) return;
    if (!draft.submissionStarted && !await persistDraft({ ...draft, submissionStarted: true })) return;
    pendingSubmission.current = {
      photoBase64: draft.base64, coords: draft.coords, idempotencyKey: draft.idempotencyKey, address: draft.address,
    };
    setDraftOpen(false);
    void submitPending();
  }

  async function submitPending() {
    const submission = pendingSubmission.current;
    if (!submission || sending.current) return;
    sending.current = true;
    setReport({ kind: 'sending' });
    try {
      const number = await sendReport(submission);
      await persistDraft(null);
      pendingSubmission.current = null;
      setReport({ kind: 'sent', id: number });
      setRefreshKey((k) => k + 1);
    } catch (e) {
      setReport({ kind: 'error', message: errorMessage(e), retryable: true });
    } finally {
      sending.current = false;
    }
  }

  const baseObscured = overlay.kind !== 'none' || !!preference || draftOpen;
  const violationObscured = overlay.kind === 'details' || draftOpen;

  return (
    <SafeAreaProvider>
      <StatusBar style={scheme === 'dark' ? 'light' : 'dark'} />
      <View style={styles.root}>
        <PhoneStatus />
        <View style={styles.content}>
          <View style={styles.content} pointerEvents={baseObscured ? 'none' : 'auto'}
            aria-hidden={baseObscured} accessibilityElementsHidden={baseObscured}
            importantForAccessibility={baseObscured ? 'no-hide-descendants' : 'auto'}>
            <View style={styles.content}>
              {tab === 'dokumenty' && <DocumentsScreen />}
              {tab === 'uslugi' && <ServicesScreen onService={onService} />}
              {tab === 'kod' && <QrScreen />}
              {tab === 'szukaj' && <SearchScreen onService={onService} active={searchActive} onActiveChange={setSearchActive}
                query={searchQuery} onQueryChange={setSearchQuery} />}
              {tab === 'wiecej' && <MoreScreen onPreference={setPreference} />}
            </View>
            {!searchActive && <TabBar active={tab} onChange={setTab} />}
          </View>
          {overlay.kind !== 'none' && (
            <View style={styles.layer} pointerEvents={violationObscured ? 'none' : 'auto'}
              aria-hidden={violationObscured} accessibilityElementsHidden={violationObscured}
              importantForAccessibility={violationObscured ? 'no-hide-descendants' : 'auto'}>
              <ViolationScreen
                refreshKey={refreshKey}
                onBack={() => setOverlay({ kind: 'none' })}
                onReport={onNewReport}
                hasDraft={!!draft}
                draftBusy={draftBusy}
                draftError={draftError}
                onDiscardDraft={() => void persistDraft(null)}
                onOpen={(id) => setOverlay({ kind: 'details', id })}
              />
            </View>
          )}
          {overlay.kind === 'details' && (
            <View style={styles.layer}>
              <ReportDetailsScreen id={overlay.id} onBack={() => setOverlay({ kind: 'violation' })} />
            </View>
          )}
          {preference && (
            <View style={styles.layer}>
              <PreferenceScreen preference={preference} onBack={() => setPreference(null)} />
            </View>
          )}
          {draftOpen && draft && (editingLocation ? (
            <LocationPicker
              initialCoords={draft.coords}
              saving={draftBusy}
              saveError={draftError}
              onCancel={() => setEditingLocation(false)}
              onConfirm={async (coords, selectedAddress) => {
                const unchanged = coords.latitude === draft.coords?.latitude && coords.longitude === draft.coords?.longitude;
                const nextAddress = selectedAddress ?? (unchanged ? draft.address : undefined);
                if (await persistDraft({ ...draft, coords, address: nextAddress })) {
                  setEditingLocation(false);
                }
              }}
            />
          ) : (
            <ReportPreview
              photo={draft}
              onBack={() => setDraftOpen(false)}
              onEditLocation={draft.submissionStarted ? undefined : () => setEditingLocation(true)}
              onEditPhoto={draft.submissionStarted ? undefined : () => setCameraOpen(true)}
              onSubmit={() => void sendDraft()}
              busy={draftBusy}
              error={draftError}
            />
          ))}
        </View>
        <PhoneHomeIndicator reserveNativeSpace={searchActive || baseObscured} />
        <MockupWatermark />
      </View>
      <CameraModal visible={cameraOpen} onPhoto={onPhoto} onClose={() => setCameraOpen(false)} />
      <ReportStatus
        state={report}
        onRetry={submitPending}
        onClose={() => {
          pendingSubmission.current = null;
          setReport({ kind: 'idle' });
        }}
      />
    </SafeAreaProvider>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.background },
  content: { flex: 1 },
  layer: { ...StyleSheet.absoluteFill, backgroundColor: colors.background },
}));
