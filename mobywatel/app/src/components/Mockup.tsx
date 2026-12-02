import { useLanguage } from '../language';
import { StyleSheet, Text, View } from 'react-native';
import { createThemedStyles } from '../appearance';

/** Czerwona plakietka w miejscu logo — na każdym ekranie. */
export function MockupBadge() {
  const { styles } = useStyles();
  const { t } = useLanguage();
  return (
    <View style={styles.badge}>
      <Text style={styles.badgeText}>{t("MAKIETA")}</Text>
    </View>
  );
}

/** Ukośny znak wodny „MAKIETA” na całym ekranie; nie przechwytuje dotyku. */
export function MockupWatermark() {
  const { styles } = useStyles();
  const { t } = useLanguage();
  return (
    <View pointerEvents="none" style={styles.watermark}>
      {Array.from({ length: 7 }, (_, i) => (
        <Text key={i} style={styles.watermarkText}>{t("MAKIETA")}</Text>
      ))}
    </View>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  badge: { backgroundColor: colors.accent, borderRadius: 7, paddingHorizontal: 8, paddingVertical: 4 },
  badgeText: { color: '#fff', fontSize: 11, fontWeight: '900', letterSpacing: 0.8 },
  watermark: {
    position: 'absolute', top: 0, right: 0, bottom: 0, left: 0, overflow: 'hidden',
    justifyContent: 'space-around', alignItems: 'center',
  },
  watermarkText: {
    fontSize: 56, fontWeight: '900', color: colors.text, opacity: 0.06,
    letterSpacing: 6, transform: [{ rotate: '-30deg' }],
  },
}));
