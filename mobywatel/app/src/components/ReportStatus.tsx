import { useLanguage } from '../language';
import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { createThemedStyles } from '../appearance';
import { radius } from '../theme';

export type ReportState =
  | { kind: 'idle' }
  | { kind: 'sending' }
  | { kind: 'sent'; id: string }
  | { kind: 'error'; message: string; retryable?: boolean };

export default function ReportStatus({ state, onClose, onRetry }: {
  state: ReportState;
  onClose: () => void;
  onRetry: () => void;
}) {
  const { styles, colors } = useStyles();
  const { t } = useLanguage();
  if (state.kind === 'idle') return null;
  return (
    // Zwykła nakładka zamiast Modal: na iOS drugi Modal nie pokaże się, gdy pierwszy (aparat) jeszcze się zamyka.
    <View style={styles.overlay}>
      <View style={styles.backdrop}>
        <View style={styles.box}>
          {state.kind === 'sending' && (
            <>
              <ActivityIndicator size="large" color={colors.text} />
              <Text style={styles.title}>{t("Wysyłanie zgłoszenia…")}</Text>
            </>
          )}
          {state.kind === 'sent' && (
            <>
              <View style={[styles.circle, { backgroundColor: colors.success }]}>
                <Ionicons name="checkmark" size={40} color="#fff" />
              </View>
              <Text style={styles.title}>{t("Zgłoszenie wysłane")}</Text>
              <Text style={styles.text}>{t('Numer zgłoszenia')}: {state.id}</Text>
              <Text style={styles.text}>{t("Rodzaj sprawy i właściwą służbę ustalimy w ciągu kilkunastu sekund. Status zobaczysz na liście „Moje zgłoszenia”.")}</Text>
            </>
          )}
          {state.kind === 'error' && (
            <>
              <View style={[styles.circle, { backgroundColor: colors.accent }]}>
                <Ionicons name="close" size={40} color="#fff" />
              </View>
              <Text style={styles.title}>{t("Nie wysłano zgłoszenia")}</Text>
              <Text style={styles.text}>{t(state.message)}</Text>
              {state.retryable && (
                <Pressable style={styles.button} onPress={onRetry} accessibilityRole="button">
                  <Text style={styles.buttonText}>{t("Spróbuj ponownie")}</Text>
                </Pressable>
              )}
            </>
          )}
          {state.kind !== 'sending' && (
            <Pressable style={styles.button} onPress={onClose}>
              <Text style={styles.buttonText}>{t("Zamknij")}</Text>
            </Pressable>
          )}
        </View>
      </View>
    </View>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  overlay: { position: 'absolute', top: 0, right: 0, bottom: 0, left: 0 },
  backdrop: { flex: 1, backgroundColor: 'rgba(0,0,0,0.65)', alignItems: 'center', justifyContent: 'center', padding: 32 },
  box: { alignSelf: 'stretch', backgroundColor: colors.surface, borderRadius: radius.lg, padding: 24, alignItems: 'center' },
  circle: { width: 72, height: 72, borderRadius: 36, alignItems: 'center', justifyContent: 'center' },
  title: { color: colors.text, fontSize: 19, fontWeight: '800', marginTop: 16, textAlign: 'center' },
  text: { color: colors.textMuted, fontSize: 14, marginTop: 6, textAlign: 'center' },
  button: { alignSelf: 'stretch', backgroundColor: colors.primary, borderRadius: radius.md, paddingVertical: 14, alignItems: 'center', marginTop: 22 },
  buttonText: { color: colors.onPrimary, fontSize: 16, fontWeight: '800' },
}));
