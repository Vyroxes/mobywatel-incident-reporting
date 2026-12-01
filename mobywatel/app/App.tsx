import { useEffect, useRef, useState } from 'react';
import { BackHandler, StyleSheet, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { MockupWatermark } from './src/components/Mockup';
import { notInMockup } from './src/components/List';
import CameraModal from './src/components/CameraModal';
import LocationPicker, { MissingLocation } from './src/components/LocationPicker';
import ReportStatus, { ReportState } from './src/components/ReportStatus';
import TabBar, { Tab } from './src/components/TabBar';
import { DocumentsScreen, MoreScreen, QrScreen, SearchScreen, ServicesScreen } from './src/screens/Screens';
import ReportDetailsScreen from './src/screens/ReportDetailsScreen';
import ViolationScreen from './src/screens/ViolationScreen';
import { Photo, photoCoords, prepareReport, ReportError, sendReport } from './src/report';
import type { Coords } from './src/coords';
import { Service, VIOLATION_ID } from './src/services';
import { colors } from './src/theme';

/** Ekran nałożony na zakładki: „Naruszenie środowiskowe” (przycisk zgłoszenia + moje zgłoszenia) albo podgląd jednego zgłoszenia. */
type Overlay = { kind: 'none' } | { kind: 'violation' } | { kind: 'details'; id: string };

/** Zdjęcie czeka na wskazanie miejsca (brak metadanych albo GPS); `start` to ostatnia znana pozycja telefonu. */
type Picking = { photo: string; reason: MissingLocation; start: Coords | null };

const errorMessage = (e: unknown) => (e instanceof ReportError ? e.message : 'Wystąpił nieoczekiwany błąd. Spróbuj ponownie.');

export default function App() {
  const [tab, setTab] = useState<Tab>('uslugi');
  const [overlay, setOverlay] = useState<Overlay>({ kind: 'none' });
  const [cameraOpen, setCameraOpen] = useState(false);
  const [report, setReport] = useState<ReportState>({ kind: 'idle' });
  const [refreshKey, setRefreshKey] = useState(0);
  const [picking, setPicking] = useState<Picking | null>(null);
  const position = useRef<Promise<Coords | null>>(Promise.resolve(null));
  const lastKnown = useRef<Coords | null>(null);

  useEffect(() => {
    const sub = BackHandler.addEventListener('hardwareBackPress', () => {
      if (picking) return setPicking(null), true;
      if (overlay.kind === 'details') return setOverlay({ kind: 'violation' }), true;
      if (overlay.kind === 'violation') return setOverlay({ kind: 'none' }), true;
      if (tab === 'uslugi') return false;
      setTab('uslugi');
      return true;
    });
    return () => sub.remove();
  }, [tab, overlay, picking]);

  function onService(s: Service) {
    if (s.id !== VIOLATION_ID) return notInMockup();
    setOverlay({ kind: 'violation' });
  }

  async function onNewReport() {
    try {
      const prepared = await prepareReport();
      position.current = prepared.position;
      prepared.position.then((here) => {
        if (here) lastKnown.current = here;
      });
      setCameraOpen(true);
    } catch (e) {
      setReport({ kind: 'error', message: errorMessage(e) });
    }
  }

  /** Aparat → GPS telefonu, plik → metadane zdjęcia; gdy ich brak, użytkownik wskazuje miejsce. */
  async function onPhoto(photo: Photo) {
    setCameraOpen(false);
    // Na GPS po zdjęciu z aparatu można poczekać kilka sekund; metadane z pliku są od razu.
    if (photo.fromCamera) setReport({ kind: 'sending' });
    const coords = await photoCoords(photo, position.current);
    if (coords) return send(photo.base64, coords);
    setReport({ kind: 'idle' });
    setPicking({ photo: photo.base64, reason: photo.fromCamera ? 'no-gps' : 'no-exif', start: lastKnown.current });
  }

  async function send(base64: string, coords: Coords) {
    setPicking(null);
    setReport({ kind: 'sending' });
    try {
      const number = await sendReport(base64, coords);
      setReport({ kind: 'sent', id: number });
      setRefreshKey((k) => k + 1);
    } catch (e) {
      setReport({ kind: 'error', message: errorMessage(e) });
    }
  }

  return (
    <SafeAreaProvider>
      <StatusBar style="light" />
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
      {picking && (
        <LocationPicker
          reason={picking.reason}
          start={picking.start}
          onCancel={() => setPicking(null)}
          onConfirm={(coords) => send(picking.photo, coords)}
        />
      )}
      <CameraModal visible={cameraOpen} onPhoto={onPhoto} onClose={() => setCameraOpen(false)} />
      <ReportStatus state={report} onClose={() => setReport({ kind: 'idle' })} />
    </SafeAreaProvider>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.background },
  content: { flex: 1 },
});
