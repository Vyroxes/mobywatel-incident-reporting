import { Alert, Pressable, StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { createThemedStyles } from '../appearance';
import { radius } from '../theme';
import { Service } from '../services';
import ServiceIcon from './ServiceIcon';
import { useLanguage } from '../language';

export function useMockupNotice() {
  const { t } = useLanguage();
  return () => Alert.alert(t('Makieta'), t('Ta funkcja nie jest dostępna w makiecie.'));
}

export function SectionHeader({ title }: { title: string }) {
  const { styles } = useStyles();
  return <Text style={styles.section}>{title}</Text>;
}

export function ServiceGroup({ items, onPress }: { items: Service[]; onPress: (s: Service) => void }) {
  const { styles, colors } = useStyles();
  const { t } = useLanguage();
  return (
    <View style={styles.card}>
      {items.map((item, i) => (
        <View key={item.id}>
          {i > 0 && <View style={styles.separator} />}
          <Pressable
            onPress={() => onPress(item)}
            style={({ pressed }) => [styles.row, pressed && styles.pressed]}
            accessibilityRole="button"
          >
            <ServiceIcon icon={item.icon} />
            <Text style={styles.rowTitle}>{t(item.title)}</Text>
            <Ionicons name="chevron-forward" size={17} color={colors.chevron} />
          </Pressable>
        </View>
      ))}
    </View>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  section: { color: colors.text, fontSize: 16, fontWeight: '700', marginTop: 20, marginBottom: 12, marginLeft: 2 },
  card: { backgroundColor: colors.surface, borderRadius: radius.lg, overflow: 'hidden' },
  separator: { height: StyleSheet.hairlineWidth, backgroundColor: colors.separator, marginHorizontal: 16 },
  row: { flexDirection: 'row', alignItems: 'center', paddingLeft: 14, paddingRight: 16, minHeight: 70 },
  pressed: { backgroundColor: colors.surfaceHigh },
  rowTitle: { flex: 1, color: colors.text, fontSize: 17, fontWeight: '600', marginLeft: 12, paddingVertical: 14 },
}));
