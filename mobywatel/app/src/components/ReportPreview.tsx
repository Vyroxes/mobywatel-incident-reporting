import { Image, Pressable, StyleSheet, Text, View } from 'react-native';
import { createThemedStyles } from '../appearance';
import { formatCoords } from '../coords';
import { useLanguage } from '../language';
import type { ReportDraft } from '../reportDraft';
import { radius } from '../theme';
import MapPicker from './MapPicker';
import Screen from './Screen';

type Props = {
  photo: ReportDraft;
  onBack: () => void;
  onEditLocation?: () => void;
  onEditPhoto?: () => void;
  onSubmit: () => void;
  busy: boolean;
  error: string | null;
};

export default function ReportPreview({ photo, onBack, onEditLocation, onEditPhoto, onSubmit, busy, error }: Props) {
  const { styles } = useStyles();
  const { t } = useLanguage();
  const { base64, coords } = photo;

  return (
    <View style={[StyleSheet.absoluteFill, styles.root]}>
      <Screen title={t('Podgląd zgłoszenia')} onBack={onBack} largeTitle={false}>
        <Image
          source={{ uri: `data:image/jpeg;base64,${base64}` }}
          resizeMode="contain"
          accessibilityLabel={t('Zdjęcie zgłoszenia')}
          style={styles.photo}
        />
        {onEditPhoto && (
          <Pressable onPress={onEditPhoto} disabled={busy} style={styles.action} accessibilityRole="button">
            <Text style={styles.link}>{t('Zmień zdjęcie')}</Text>
          </Pressable>
        )}
        <Text style={styles.title}>{t('Miejsce zdarzenia')}</Text>
        {coords ? (
          <>
            <View style={styles.map}>
              <MapPicker center={coords} pin={coords} />
            </View>
            <Text style={styles.details}>{formatCoords(coords)}</Text>
            <Text style={styles.details}>{photo.address || t('Adres niedostępny')}</Text>
          </>
        ) : <Text style={styles.details}>{t('Wskaż miejsce, aby wysłać zgłoszenie.')}</Text>}
        {onEditLocation ? (
          <Pressable onPress={onEditLocation} disabled={busy} style={styles.action} accessibilityRole="button">
            <Text style={styles.link}>{t(coords ? 'Zmień miejsce' : 'Wskaż miejsce')}</Text>
          </Pressable>
        ) : <Text style={styles.details}>{t('Ponowienie wysyłki użyje wcześniej potwierdzonego miejsca.')}</Text>}
        {error && <Text accessibilityRole="alert" style={styles.error}>{t(error)}</Text>}
        <Pressable
          onPress={onSubmit}
          disabled={!coords || busy}
          style={[styles.action, styles.submit, (!coords || busy) && styles.disabled]}
          accessibilityRole="button"
          accessibilityState={{ disabled: !coords || busy }}
        >
          <Text style={styles.submitLabel}>{t('Wyślij zgłoszenie')}</Text>
        </Pressable>
      </Screen>
    </View>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  root: { backgroundColor: colors.background },
  photo: { width: '100%', height: 240, borderRadius: radius.lg, backgroundColor: colors.surfaceHigh },
  title: { color: colors.text, fontSize: 18, fontWeight: '700', marginVertical: 12 },
  map: { height: 200, borderRadius: radius.lg, overflow: 'hidden', backgroundColor: colors.surfaceHigh },
  details: { color: colors.textMuted, fontSize: 14, marginTop: 8 },
  error: { color: colors.error, fontSize: 14, marginTop: 8 },
  action: { minHeight: 48, justifyContent: 'center', alignItems: 'center', marginTop: 8, borderRadius: radius.md },
  link: { color: colors.link, fontSize: 16, fontWeight: '600' },
  submit: { backgroundColor: colors.primary },
  disabled: { opacity: 0.45 },
  submitLabel: { color: colors.onPrimary, fontSize: 16, fontWeight: '700' },
}));
