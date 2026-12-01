import { useEffect, useRef, useState } from 'react';
import { BackHandler, StyleSheet, View } from 'react-native';
import { StatusBar } from 'expo-status-bar';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { MockupWatermark } from './src/components/Mockup';
import { notInMockup } from './src/components/List';
import CameraModal from './src/components/CameraModal';
import ReportStatus, { ReportState } from './src/components/ReportStatus';
import TabBar, { Tab } from './src/components/TabBar';
import { DocumentsScreen, MoreScreen, QrScreen, SearchScreen, ServicesScreen } from './src/screens/Screens';
import ViolationScreen from './src/screens/ViolationScreen';
import { Photo, photoCoords, prepareReport, ReportError, sendReport } from './src/report';
import type { Coords } from './src/api';
import { Service, VIOLATION_ID } from './src/services';
import { colors } from './src/theme';

const errorMessage = (e: unknown) => (e instanceof ReportError ? e.message : 'Wystąpił nieoczekiwany błąd. Spróbuj ponownie.');

export default function App() {
  const [tab, setTab] = useState<Tab>('uslugi');
  const [violationOpen, setViolationOpen] = useState(false);
  const [cameraOpen, setCameraOpen] = useState(false);
  const [report, setReport] = useState<ReportState>({ kind: 'idle' });
  const [refreshKey, setRefreshKey] = useState(0);
  const position = useRef<Promise<Coords | null>>(Promise.resolve(null));

  useEffect(() => {
    const sub = BackHandler.addEventListener('hardwareBackPress', () => {
      if (violationOpen) return setViolationOpen(false), true;
      if (tab === 'uslugi') return false;
      setTab('uslugi');
      return true;
    });
    return () => sub.remove();
  }, [tab, violationOpen]);

  function onService(s: Service) {
    if (s.id !== VIOLATION_ID) return notInMockup();
    setViolationOpen(true);
  }

  async function onNewReport() {
    try {
      const prepared = await prepareReport();
      position.current = prepared.position;
      setCameraOpen(true);
    } catch (e) {
      setReport({ kind: 'error', message: errorMessage(e) });
    }
  }

  async function onPhoto(photo: Photo) {
    setCameraOpen(false);
    setReport({ kind: 'sending' });
    try {
      const number = await sendReport(photo.base64, await photoCoords(photo, position.current));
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
          {violationOpen ? (
            <ViolationScreen refreshKey={refreshKey} onBack={() => setViolationOpen(false)} onReport={onNewReport} />
          ) : (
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
            setViolationOpen(false);
            setTab(t);
          }}
        />
        <MockupWatermark />
      </View>
      <CameraModal visible={cameraOpen} onPhoto={onPhoto} onClose={() => setCameraOpen(false)} />
      <ReportStatus state={report} onClose={() => setReport({ kind: 'idle' })} />
    </SafeAreaProvider>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.background },
  content: { flex: 1 },
});
