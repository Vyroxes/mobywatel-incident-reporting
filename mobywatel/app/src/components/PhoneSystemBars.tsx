import { useEffect, useState } from 'react';
import { Ionicons } from '@expo/vector-icons';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Platform, StyleSheet, Text, View } from 'react-native';
import Svg, { Rect } from 'react-native-svg';
import { createThemedStyles } from '../appearance';

const formatClock = () => new Date().toLocaleTimeString('pl-PL', { hour: '2-digit', minute: '2-digit' });

export function PhoneStatus() {
  const { styles, colors } = useStyles();
  const [time, setTime] = useState(formatClock);
  useEffect(() => {
    if (Platform.OS !== 'web') return;
    const interval = setInterval(() => setTime(formatClock()), 1000);
    return () => clearInterval(interval);
  }, []);
  if (Platform.OS !== 'web') return null;
  return (
    <View style={styles.status} accessible={false}>
      <Text style={styles.time}>{time}</Text>
      <View style={styles.notchArea} pointerEvents="none" aria-hidden>
        <View style={styles.notch}>
          <View style={styles.camera}><View style={styles.cameraGlass} /></View>
        </View>
      </View>
      <View style={styles.indicators} aria-hidden>
        <Ionicons name="cellular" size={16} color={colors.text} />
        <Ionicons name="wifi" size={17} color={colors.text} />
        <Svg width={23} height={13} viewBox="0 0 23 13">
          <Rect x={0.5} y={1} width={19} height={11} rx={3} stroke={colors.text} fill="none" opacity={0.55} />
          <Rect x={2} y={2.5} width={16} height={8} rx={1.8} fill={colors.text} />
          <Rect x={21} y={4.5} width={1.5} height={4} rx={0.75} fill={colors.text} opacity={0.65} />
        </Svg>
      </View>
    </View>
  );
}

export function PhoneHomeIndicator({ reserveNativeSpace }: { reserveNativeSpace: boolean }) {
  const { styles } = useStyles();
  const { bottom } = useSafeAreaInsets();
  if (Platform.OS !== 'web') return reserveNativeSpace ? <View style={{ height: bottom }} /> : null;
  return <View style={styles.home}><View style={styles.handle} /></View>;
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  status: { minHeight: 40, paddingHorizontal: 23, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', backgroundColor: colors.background, zIndex: 5 },
  time: { color: colors.text, fontWeight: '700', fontSize: 14, fontVariant: ['tabular-nums'] },
  notchArea: { ...StyleSheet.absoluteFill, alignItems: 'center', justifyContent: 'center' },
  notch: { width: 78, height: 25, borderRadius: 14, backgroundColor: '#050608',
    borderWidth: StyleSheet.hairlineWidth, borderColor: '#272B34', justifyContent: 'center', alignItems: 'flex-end', paddingRight: 8 },
  camera: { height: 11, width: 11, borderRadius: 6, backgroundColor: '#101729', borderWidth: 1,
    borderColor: '#242F49', alignItems: 'center', justifyContent: 'center' },
  cameraGlass: { height: 5, width: 5, borderRadius: 3, backgroundColor: '#34466C' },
  indicators: { flexDirection: 'row', alignItems: 'center', gap: 5 },
  home: { height: 17, alignItems: 'center', justifyContent: 'center', backgroundColor: colors.background, zIndex: 5 },
  handle: { width: 87, height: 3, borderRadius: 2, backgroundColor: colors.chevron },
}));
