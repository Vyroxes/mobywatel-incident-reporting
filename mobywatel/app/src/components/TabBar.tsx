import { Pressable, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Ionicons } from '@expo/vector-icons';
import { createThemedStyles } from '../appearance';
import type { IconName } from '../services';
import { useLanguage } from '../language';

export type Tab = 'dokumenty' | 'uslugi' | 'kod' | 'szukaj' | 'wiecej';

const TABS: { key: Tab; label: string; icon: IconName; selected: IconName }[] = [
  { key: 'dokumenty', label: 'Dokumenty', icon: 'albums-outline', selected: 'albums' },
  { key: 'uslugi', label: 'Usługi', icon: 'folder-outline', selected: 'folder' },
  { key: 'kod', label: 'Kod QR', icon: 'scan-outline', selected: 'scan' },
  { key: 'szukaj', label: 'Szukaj', icon: 'search-outline', selected: 'search' },
  { key: 'wiecej', label: 'Więcej', icon: 'grid-outline', selected: 'grid' },
];

export default function TabBar({ active, onChange }: { active: Tab; onChange: (t: Tab) => void }) {
  const { styles, colors } = useStyles();
  const { t } = useLanguage();
  const { bottom } = useSafeAreaInsets();
  return (
    <View style={[styles.bar, { paddingBottom: Math.max(bottom, 5) }]}>
      {TABS.map((tab) => {
        const selected = tab.key === active;
        const color = selected ? colors.link : colors.tabInactive;
        return (
          <Pressable key={tab.key} style={styles.tab} onPress={() => onChange(tab.key)}
            accessibilityRole="tab" accessibilityLabel={t(tab.label)} aria-selected={selected} accessibilityState={{ selected }}>
            <View style={[styles.icon, selected && styles.selected]}>
              <Ionicons name={selected ? tab.selected : tab.icon} size={22} color={color} />
            </View>
            <Text style={[styles.label, { color }]}>{t(tab.label)}</Text>
          </Pressable>
        );
      })}
    </View>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  bar: { flexDirection: 'row', backgroundColor: colors.background, paddingTop: 5 },
  tab: { flex: 1, minHeight: 50, alignItems: 'center', justifyContent: 'center', gap: 3 },
  icon: { width: 46, height: 28, borderRadius: 13, alignItems: 'center', justifyContent: 'center' },
  selected: { backgroundColor: colors.tabSelection },
  label: { fontSize: 10, fontWeight: '700', textAlign: 'center' },
}));
