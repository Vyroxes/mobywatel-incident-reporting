import { Pressable, StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { createThemedStyles } from '../appearance';
import { radius } from '../theme';
import { Service } from '../services';
import ServiceIcon from './ServiceIcon';
import { useLanguage } from '../language';

const ROW_INSET = 12;
const ICON_SIZE = 30;
const ICON_GAP = 12;

export function SectionHeader({ title }: { title: string }) {
  const { styles } = useStyles();
  return <Text style={styles.section}>{title}</Text>;
}

export function ServiceGroup({ items, onPress, subtitle, separate = false, showIcons = true }: {
  items: Service[]; onPress: (s: Service) => void; subtitle?: string; separate?: boolean; showIcons?: boolean;
}) {
  const { styles, colors } = useStyles();
  const { t } = useLanguage();
  return (
    <View style={separate ? styles.tiles : styles.card}>
      {items.map((item, i) => (
        <View key={item.id}>
          {!separate && i > 0 && <View style={[styles.separator, showIcons && styles.separatorWithIcon]} />}
          <Pressable
            onPress={() => onPress(item)}
            style={({ pressed }) => [styles.row, separate && styles.tile, pressed && styles.pressed]}
            accessibilityRole="button"
            accessibilityLabel={t(item.title)}
          >
            {showIcons && <ServiceIcon icon={item.icon} size={ICON_SIZE} />}
            <View style={[styles.rowCopy, showIcons && styles.iconSpacing]}>
              <Text style={styles.rowTitle}>{t(item.title)}</Text>
              {subtitle && <Text style={styles.subtitle}>{subtitle}</Text>}
            </View>
            <Ionicons name="chevron-forward" size={17} color={colors.text} />
          </Pressable>
        </View>
      ))}
    </View>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  section: { color: colors.text, fontSize: 14, fontWeight: '700', marginTop: 14, marginBottom: 9, marginLeft: 2 },
  iconSpacing: { marginLeft: ICON_GAP },
  tiles: { gap: 7 },
  tile: { backgroundColor: colors.surface, borderRadius: 12 },
  card: { backgroundColor: colors.surface, borderRadius: radius.lg, overflow: 'hidden' },
  separator: { height: StyleSheet.hairlineWidth, backgroundColor: colors.separator, marginHorizontal: ROW_INSET },
  separatorWithIcon: { marginLeft: ROW_INSET + ICON_SIZE + ICON_GAP },
  row: { flexDirection: 'row', alignItems: 'center', paddingHorizontal: ROW_INSET, paddingVertical: 17, minHeight: 59 },
  pressed: { backgroundColor: colors.surfaceHigh },
  rowCopy: { flex: 1, gap: 3 },
  rowTitle: { color: colors.text, fontSize: 15, fontWeight: '600' },
  subtitle: { color: colors.textMuted, fontSize: 12 },
}));
