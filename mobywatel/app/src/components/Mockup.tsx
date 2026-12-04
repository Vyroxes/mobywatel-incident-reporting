import { useLanguage } from '../language';
import { Ionicons } from '@expo/vector-icons';
import { StyleSheet, Text, View } from 'react-native';
import Svg, { Path } from 'react-native-svg';
import { createThemedStyles } from '../appearance';

/** Stylizowany orzełek makiety. */
export function MockupBadge({ document = false }: { document?: boolean }) {
  const { styles } = useStyles();
  const { t } = useLanguage();
  return (
    <View style={[styles.badge, document && styles.document]} accessible={!document} accessibilityRole="image" accessibilityLabel={document ? undefined : t('MAKIETA')}>
      <Svg width={21} height={21} viewBox="0 0 24 24" fill="#fff">
        <Path d="M12 5.4 14.2 4l2.8 1.1-2.2 1.2-1 2.8 3.8-.9 3.4-3v4.4l-3.1 3.1 3.1-.9-1.6 3.2-3.7 1.2 2 2-2.2 1.3-2.2-2.1v2l1.5 2h-5.6l1.5-2v-2l-2.2 2.1-2.2-1.3 2-2L4.6 15 3 11.8l3.1.9L3 9.6V5.2l3.4 3 3.8.9V7.2Z" />
      </Svg>
      {document && <View style={styles.check}>
        <Ionicons name="checkmark" size={9} color="#123C2A" />
      </View>}
    </View>
  );
}

export function MockupWatermark() {
  const { styles } = useStyles();
  const { t } = useLanguage();
  return (
    <View pointerEvents="none" accessibilityElementsHidden importantForAccessibility="no-hide-descendants"
      aria-hidden style={styles.watermark}>
      {Array.from({ length: 7 }, (_, index) => (
        <Text key={index} style={styles.watermarkText}>{t('MAKIETA')}</Text>
      ))}
    </View>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  watermark: { ...StyleSheet.absoluteFill, zIndex: 4, overflow: 'hidden', alignItems: 'center', justifyContent: 'space-around' },
  watermarkText: { color: colors.text, opacity: 0.03, fontSize: 49, fontWeight: '900',
    letterSpacing: 6, transform: [{ rotate: '-30deg' }] },
  document: { backgroundColor: "#FFFFFF22" },
  check: { position: "absolute", bottom: -3, right: -3, borderRadius: 8, padding: 1, backgroundColor: "#92E2A6" },
  badge: { width: 30, height: 28, borderRadius: 7, backgroundColor: colors.accent, alignItems: 'center', justifyContent: 'center' },
}));
