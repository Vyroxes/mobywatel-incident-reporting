import { useEffect, useRef, useState } from 'react';
import { BackHandler, StyleSheet, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { MockupWatermark } from './src/components/Mockup';
import { useMockupNotice } from './src/components/List';
import { LanguageProvider } from './src/language';
import CameraModal from './src/components/CameraModal';
import LocationPicker from './src/components/LocationPicker';
import ReportPreview from './src/components/ReportPreview';
import ReportStatus, { ReportState } from './src/components/ReportStatus';
import TabBar, { Tab } from './src/components/TabBar';
import { DocumentsScreen, MoreScreen, QrScreen, SearchScreen, ServicesScreen } from './src/screens/Screens';
import ReportDetailsScreen from './src/screens/ReportDetailsScreen';
import ViolationScreen from './src/screens/ViolationScreen';
import { newReportSubmission, Photo, prepareReport, ReportError, ReportSubmission, sendReport } from './src/report';
import type { Coords } from './src/coords';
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
  const notInMockup = useMockupNotice();
  const [tab, setTab] = useState<Tab>('uslugi');
  const [overlay, setOverlay] = useState<Overlay>({ kind: 'none' });
  const [cameraOpen, setCameraOpen] = useState(false);
  const [report, setReport] = useState<ReportState>({ kind: 'idle' });
  const pendingSubmission = useRef<ReportSubmission | null>(null);
  const sending = useRef(false);
  const [refreshKey, setRefreshKey] = useState(0);
  const [draft, setDraft] = useState<Photo | null>(null);
  const [editingLocation, setEditingLocation] = useState(false);

  useEffect(() => {
    const sub = BackHandler.addEventListener('hardwareBackPress', () => {
      if (editingLocation) return setEditingLocation(false), true;
      if (draft) return setDraft(null), true;
      if (overlay.kind === 'details') return setOverlay({ kind: 'violation' }), true;
      if (overlay.kind === 'violation') return setOverlay({ kind: 'none' }), true;
      if (tab === 'uslugi') return false;
      setTab('uslugi');
      return true;
    });
    return () => sub.remove();
  }, [tab, overlay, draft, editingLocation]);

  function onService(s: Service) {
    if (s.id !== VIOLATION_ID) return notInMockup();
    setOverlay({ kind: 'violation' });
  }

  async function onNewReport() {
    try {
      await prepareReport();
      setCameraOpen(true);
    } catch (e) {
      setReport({ kind: 'error', message: errorMessage(e) });
    }
  }

  function onPhoto(photo: Photo) {
    setCameraOpen(false);
    setDraft(photo);
    setEditingLocation(!photo.coords);
  }

  function send(base64: string, coords: Coords) {
    if (pendingSubmission.current) return;
    try {
      pendingSubmission.current = newReportSubmission(base64, coords);
    } catch (e) {
      setReport({ kind: 'error', message: errorMessage(e) });
      return;
    }
    setDraft(null);
    void submitPending();
  }

  async function submitPending() {
    const submission = pendingSubmission.current;
    if (!submission || sending.current) return;
    sending.current = true;
    setReport({ kind: 'sending' });
    try {
      const number = await sendReport(submission);
      pendingSubmission.current = null;
      setReport({ kind: 'sent', id: number });
      setRefreshKey((k) => k + 1);
    } catch (e) {
      setReport({ kind: 'error', message: errorMessage(e), retryable: true });
    } finally {
      sending.current = false;
    }
  }

  return (
    <SafeAreaProvider>
      <StatusBar style={scheme === 'dark' ? 'light' : 'dark'} />
      <View style={styles.root}>
        <View style={styles.content}>
          {overlay.kind === 'violation' && (
            <ViolationScreen
              refreshKey={refreshKey}
              onBack={() => setOverlay({ kind: 'none' })}
              onReport={onNewReport}
              onOpen={(id) => setOverlay({ kind: 'details', id })}
            />
          )}
          {overlay.kind === 'details' && (
            <ReportDetailsScreen id={overlay.id} onBack={() => setOverlay({ kind: 'violation' })} />
          )}
          {overlay.kind === 'none' && (
            <>
              {tab === 'dokumenty' && <DocumentsScreen />}
              {tab === 'uslugi' && <ServicesScreen onService={onService} />}
              {tab === 'kod' && <QrScreen />}
              {tab === 'szukaj' && <SearchScreen onService={onService} />}
              {tab === 'wiecej' && <MoreScreen />}
            </>
          )}
        </View>
        <TabBar
          active={tab}
          onChange={(t) => {
            setOverlay({ kind: 'none' });
            setTab(t);
          }}
        />
        <MockupWatermark />
      </View>
      {draft && (editingLocation ? (
        <LocationPicker
          initialCoords={draft.coords}
          onCancel={() => setEditingLocation(false)}
          onConfirm={(coords) => {
            setDraft({ ...draft, coords });
            setEditingLocation(false);
          }}
        />
      ) : (
        <ReportPreview
          photo={draft}
          onBack={() => setDraft(null)}
          onEditLocation={() => setEditingLocation(true)}
          onSubmit={() => { if (draft.coords) send(draft.base64, draft.coords); }}
        />
      ))}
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
}));
