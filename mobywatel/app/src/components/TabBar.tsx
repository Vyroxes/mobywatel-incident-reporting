import { Pressable, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Ionicons } from '@expo/vector-icons';
import { createThemedStyles } from '../appearance';
import { IconName } from '../services';
import { useLanguage } from '../language';

export type Tab = 'dokumenty' | 'uslugi' | 'kod' | 'szukaj' | 'wiecej';

const TABS: { key: Tab; label: string; icon: IconName; iconActive: IconName }[] = [
  { key: 'dokumenty', label: 'Dokumenty', icon: 'albums-outline', iconActive: 'albums' },
  { key: 'uslugi', label: 'Usługi', icon: 'folder-outline', iconActive: 'folder' },
  { key: 'kod', label: 'Kod QR', icon: 'scan-outline', iconActive: 'scan' },
  { key: 'szukaj', label: 'Szukaj', icon: 'search-outline', iconActive: 'search' },
  { key: 'wiecej', label: 'Więcej', icon: 'apps-outline', iconActive: 'apps' },
];

export default function TabBar({ active, onChange }: { active: Tab; onChange: (t: Tab) => void }) {
  const { styles, colors } = useStyles();
  const { t: translate } = useLanguage();
  const insets = useSafeAreaInsets();
  return (
    <View style={[styles.bar, { paddingBottom: Math.max(insets.bottom, 8) }]}>
      {TABS.map((t) => {
        const on = t.key === active;
        const color = on ? colors.tabActive : colors.tabInactive;
        return (
          <Pressable key={t.key} style={styles.tab} onPress={() => onChange(t.key)} accessibilityRole="tab" accessibilityState={{ selected: on }}>
            <Ionicons name={on ? t.iconActive : t.icon} size={24} color={color} />
            <Text style={[styles.label, { color }]}>{translate(t.label)}</Text>
          </Pressable>
        );
      })}
    </View>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  bar: {
    flexDirection: 'row', backgroundColor: colors.surface, paddingTop: 8,
    borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: colors.separator,
  },
  tab: { flex: 1, alignItems: 'center' },
  label: { fontSize: 11, marginTop: 3, fontWeight: '600' },
}));
