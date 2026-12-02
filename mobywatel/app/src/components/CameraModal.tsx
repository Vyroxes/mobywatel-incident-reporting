import { useLanguage } from '../language';
import { useRef, useState } from 'react';
import { ActivityIndicator, Modal, Platform, Pressable, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { CameraView } from 'expo-camera';
import * as ImagePicker from 'expo-image-picker';
import { ImageManipulator, SaveFormat } from 'expo-image-manipulator';
import { Ionicons } from '@expo/vector-icons';
import { MockupBadge } from './Mockup';
import { coordsFromExif, coordsFromFile } from '../coords';
import type { Photo } from '../report';

const MAX_PHOTO_DIMENSION = 2048;

type Props = { visible: boolean; onPhoto: (photo: Photo) => void; onClose: () => void };

async function toPhoto(source: {
  uri: string;
  width: number;
  height: number;
  base64?: string | null;
  exif?: Record<string, unknown> | null;
}): Promise<Photo> {
  const original = source.base64?.replace(/^data:[^,]*,/, '');
  const coords = coordsFromExif(source.exif) ?? (original ? coordsFromFile(original) : null);
  const context = ImageManipulator.manipulate(source.uri);
  try {
    if (Math.max(source.width, source.height) > MAX_PHOTO_DIMENSION) {
      context.resize(source.width >= source.height
        ? { width: MAX_PHOTO_DIMENSION }
        : { height: MAX_PHOTO_DIMENSION });
    }
    const image = await context.renderAsync();
    try {
      const { base64, uri } = await image.saveAsync({ format: SaveFormat.JPEG, compress: 0.8, base64: true });
      if (Platform.OS === 'web' && uri.startsWith('blob:')) URL.revokeObjectURL(uri);
      if (!base64) throw new Error('Brak przetworzonego zdjęcia.');
      return { base64: base64.replace(/^data:[^,]*,/, ''), coords };
    } finally {
      image.release();
    }
  } finally {
    context.release();
  }
}

export default function CameraModal({ visible, onPhoto, onClose }: Props) {
  const { t } = useLanguage();
  const insets = useSafeAreaInsets();
  const camera = useRef<CameraView>(null);
  const session = useRef(0);
  const [busy, setBusy] = useState(false);
  const [photoError, setPhotoError] = useState(false);

  function close() {
    session.current++;
    setPhotoError(false);
    onClose();
  }

  async function shoot() {
    if (busy) return;
    const activeSession = session.current;
    setBusy(true);
    setPhotoError(false);
    try {
      const pic = await camera.current?.takePictureAsync({ quality: 1, base64: true, exif: true });
      if (!pic || session.current !== activeSession) return;
      const photo = await toPhoto(pic);
      if (session.current === activeSession) onPhoto(photo);
    } catch {
      if (session.current === activeSession) setPhotoError(true);
    } finally {
      setBusy(false);
    }
  }

  async function pickFromLibrary() {
    if (busy) return;
    const activeSession = session.current;
    setBusy(true);
    setPhotoError(false);
    try {
      const result = await ImagePicker.launchImageLibraryAsync({ mediaTypes: ['images'], quality: 1, base64: true, exif: true });
      const asset = result.assets?.[0];
      if (result.canceled || !asset || session.current !== activeSession) return;
      const photo = await toPhoto(asset);
      if (session.current === activeSession) onPhoto(photo);
    } catch {
      if (session.current === activeSession) setPhotoError(true);
    } finally {
      setBusy(false);
    }
  }

  return (
    <Modal visible={visible} animationType="slide" presentationStyle="fullScreen" onRequestClose={close}>
      <View style={styles.root}>
        {visible && <CameraView ref={camera} style={StyleSheet.absoluteFill} facing="back" />}

        <View style={[styles.top, { paddingTop: insets.top + 8 }]}>
          <Pressable onPress={close} hitSlop={12} style={styles.roundBtn} accessibilityLabel={t("Zamknij aparat")}>
            <Ionicons name="close" size={26} color="#fff" />
          </Pressable>
          <MockupBadge />
          <View style={{ width: 44 }} />
        </View>

        {photoError && (
          <Text accessibilityRole="alert" style={[styles.error, { top: insets.top + 60 }]}>
            {t("Nie udało się przygotować zdjęcia.")}
          </Text>
        )}

        <View style={[styles.bottom, { paddingBottom: insets.bottom + 24 }]}>
          <Pressable onPress={pickFromLibrary} style={styles.sideBtn} accessibilityLabel={t("Wybierz z biblioteki")}>
            <Ionicons name="images" size={26} color="#fff" />
            <Text style={styles.sideText}>{t("Biblioteka")}</Text>
          </Pressable>

          <Pressable onPress={shoot} style={styles.shutterOuter} accessibilityLabel={t("Zrób zdjęcie")}>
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
  error: {
    position: 'absolute', left: 16, right: 16, color: '#fff', backgroundColor: '#7b2626',
    padding: 10, borderRadius: 8, textAlign: 'center',
  },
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
