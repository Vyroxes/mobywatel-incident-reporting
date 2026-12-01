import { useRef, useState } from 'react';
import { ActivityIndicator, Modal, Pressable, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { CameraView } from 'expo-camera';
import * as ImagePicker from 'expo-image-picker';
import { Ionicons } from '@expo/vector-icons';
import { MockupBadge } from './Mockup';
import { coordsFromExif, coordsFromJpeg } from '../coords';
import type { Photo } from '../report';

const QUALITY = 0.5;

type Props = { visible: boolean; onPhoto: (photo: Photo) => void; onClose: () => void };

/**
 * Pełnoekranowy aparat z migawką i przyciskiem wyboru zdjęcia z biblioteki telefonu.
 * Zdjęcie z biblioteki wraca z miejscem z metadanych EXIF (jeśli je ma); miejsce zdjęcia z aparatu ustala GPS telefonu.
 */
export default function CameraModal({ visible, onPhoto, onClose }: Props) {
  const insets = useSafeAreaInsets();
  const camera = useRef<CameraView>(null);
  const [busy, setBusy] = useState(false);

  async function shoot() {
    if (busy) return;
    setBusy(true);
    try {
      const pic = await camera.current?.takePictureAsync({ quality: QUALITY, base64: true });
      // W przeglądarce expo-camera zwraca data URL („data:image/jpeg;base64,…”), na telefonie sam base64.
      if (pic?.base64) onPhoto({ base64: pic.base64.replace(/^data:[^,]*,/, ''), fromCamera: true, embedded: null });
    } finally {
      setBusy(false);
    }
  }

  async function pickFromLibrary() {
    if (busy) return;
    setBusy(true);
    try {
      const result = await ImagePicker.launchImageLibraryAsync({ mediaTypes: ['images'], quality: QUALITY, base64: true, exif: true });
      const asset = result.assets?.[0];
      if (result.canceled || !asset?.base64) return;
      // Telefon oddaje EXIF w polu `exif`; przeglądarka nie, ale jej base64 to surowy plik z metadanymi.
      const embedded = coordsFromExif(asset.exif) ?? coordsFromJpeg(asset.base64);
      onPhoto({ base64: asset.base64, fromCamera: false, embedded });
    } finally {
      setBusy(false);
    }
  }

  return (
    <Modal visible={visible} animationType="slide" presentationStyle="fullScreen" onRequestClose={onClose}>
      <View style={styles.root}>
        {visible && <CameraView ref={camera} style={StyleSheet.absoluteFill} facing="back" />}

        <View style={[styles.top, { paddingTop: insets.top + 8 }]}>
          <Pressable onPress={onClose} hitSlop={12} style={styles.roundBtn} accessibilityLabel="Zamknij aparat">
            <Ionicons name="close" size={26} color="#fff" />
          </Pressable>
          <MockupBadge />
          <View style={{ width: 44 }} />
        </View>

        <View style={[styles.bottom, { paddingBottom: insets.bottom + 24 }]}>
          <Pressable onPress={pickFromLibrary} style={styles.sideBtn} accessibilityLabel="Wybierz z biblioteki">
            <Ionicons name="images" size={26} color="#fff" />
            <Text style={styles.sideText}>Biblioteka</Text>
          </Pressable>

          <Pressable onPress={shoot} style={styles.shutterOuter} accessibilityLabel="Zrób zdjęcie">
            <View style={styles.shutterInner}>{busy && <ActivityIndicator color="#151515" />}</View>
          </Pressable>

          <View style={styles.sideBtn} />
        </View>
      </View>
    </Modal>
  );
}

const styles = StyleSheet.create({
  root: { flex: 1, backgroundColor: '#000' },
  top: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 16 },
  roundBtn: {
    width: 44, height: 44, borderRadius: 22, backgroundColor: 'rgba(0,0,0,0.45)',
    alignItems: 'center', justifyContent: 'center',
  },
  bottom: {
    position: 'absolute', left: 0, right: 0, bottom: 0, paddingTop: 20,
    flexDirection: 'row', alignItems: 'center', justifyContent: 'space-around',
    backgroundColor: 'rgba(0,0,0,0.45)',
  },
  sideBtn: { width: 76, alignItems: 'center' },
  sideText: { color: '#fff', fontSize: 12, marginTop: 4, fontWeight: '600' },
  shutterOuter: {
    width: 78, height: 78, borderRadius: 39, borderWidth: 4, borderColor: '#fff',
    alignItems: 'center', justifyContent: 'center',
  },
  shutterInner: { width: 62, height: 62, borderRadius: 31, backgroundColor: '#fff', alignItems: 'center', justifyContent: 'center' },
});
