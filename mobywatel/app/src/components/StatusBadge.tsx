import { StyleSheet, Text, View } from 'react-native';
import type { ReportStatus } from '../api';
import { REPORT_STATUS } from '../i18n';
import { useLanguage } from '../language';
import { useAppearance } from '../appearance';

const lightStatusColors: Record<string, string> = {
  '#8C9BB0': '#4C596B',
  '#F2B23E': '#785000',
  '#6FB6FF': '#1454A4',
  '#2FA463': '#1D7447',
  '#FF8A3D': '#8A3900',
  '#E3243B': '#9E202F',
};

export default function StatusBadge({ status }: { status: ReportStatus }) {
  const { t } = useLanguage();
  const { colors, scheme } = useAppearance();
  const info = REPORT_STATUS[status];
  const darkColor = status === 'EMERGENCY' ? colors.error : info.color;
  const color = scheme === 'dark' ? darkColor : lightStatusColors[info.color] ?? colors.text;
  return (
    <View style={[styles.badge, { backgroundColor: `${color}1A`, borderColor: color }]}>
      <View style={[styles.dot, { backgroundColor: color }]} />
      <Text style={[styles.text, { color }]}>{t(info.label)}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  badge: {
    flexDirection: 'row', alignItems: 'center', alignSelf: 'flex-start', borderWidth: 1,
    borderRadius: 99, paddingHorizontal: 9, paddingVertical: 3, gap: 6,
  },
  dot: { width: 7, height: 7, borderRadius: 4 },
  text: { fontSize: 12, fontWeight: '800' },
});
