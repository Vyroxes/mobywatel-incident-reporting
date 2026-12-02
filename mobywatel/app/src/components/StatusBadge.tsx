import { StyleSheet, Text, View } from 'react-native';
import type { ReportStatus } from '../api';
import { REPORT_STATUS } from '../i18n';
import { useLanguage } from '../language';

export default function StatusBadge({ status }: { status: ReportStatus }) {
  const { t } = useLanguage();
  const info = REPORT_STATUS[status];
  return (
    <View style={[styles.badge, { backgroundColor: `${info.color}2E`, borderColor: info.color }]}>
      <View style={[styles.dot, { backgroundColor: info.color }]} />
      <Text style={[styles.text, { color: info.color }]}>{t(info.label)}</Text>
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
