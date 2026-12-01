import { useState } from 'react';
import { Pressable, StyleSheet, Text, TextInput, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import Screen from '../components/Screen';
import { notInMockup, SectionHeader, ServiceGroup } from '../components/List';
import { SECTIONS, Service } from '../services';
import { colors, radius } from '../theme';

type OnService = { onService: (s: Service) => void };

const HeaderIcons = () => (
  <>
    {(['chatbubble-ellipses-outline', 'mail-outline', 'notifications-outline'] as const).map((n) => (
      <Pressable key={n} onPress={notInMockup} hitSlop={6}>
        <Ionicons name={n} size={22} color={colors.text} />
      </Pressable>
    ))}
  </>
);

export function DocumentsScreen() {
  return (
    <Screen title="Dokumenty" headerRight={<HeaderIcons />}>
      <View style={styles.actions}>
        <Pressable onPress={notInMockup}><Text style={styles.link}>Zarządzaj</Text></Pressable>
        <Pressable onPress={notInMockup}><Text style={styles.link}>Dodaj</Text></Pressable>
      </View>
      <Pressable onPress={notInMockup} style={styles.docPlaceholder}>
        <Ionicons name="lock-closed-outline" size={28} color={colors.textMuted} />
        <Text style={styles.docTitle}>Dokumenty niedostępne</Text>
        <Text style={styles.muted}>W makiecie nie są wyświetlane żadne dokumenty.</Text>
      </Pressable>
    </Screen>
  );
}

export function ServicesScreen({ onService }: OnService) {
  return (
    <Screen title="Usługi">
      <SearchBox onPress={notInMockup} />
      <Pressable onPress={notInMockup} hitSlop={8} style={styles.customize}>
        <Text style={styles.link}>Dostosuj widok</Text>
      </Pressable>
      {SECTIONS.map((sec) => (
        <View key={sec.title}>
          <SectionHeader title={sec.title} />
          <ServiceGroup items={sec.items} onPress={onService} />
        </View>
      ))}
    </Screen>
  );
}

export function SearchScreen({ onService }: OnService) {
  const [q, setQ] = useState('');
  const all = SECTIONS.flatMap((s) => s.items);
  const found = q.trim() ? all.filter((s) => s.title.toLowerCase().includes(q.trim().toLowerCase())) : [];
  return (
    <Screen title="Szukaj">
      <SearchBox value={q} onChangeText={setQ} />
      {q.trim() !== '' &&
        (found.length ? (
          <View style={{ marginTop: 14 }}>
            <ServiceGroup items={found} onPress={onService} />
          </View>
        ) : (
          <Text style={[styles.muted, { marginTop: 20, textAlign: 'center' }]}>Brak wyników</Text>
        ))}
    </Screen>
  );
}

export function QrScreen() {
  return (
    <Screen title="Kod QR">
      <View style={styles.qrBox}>
        <Ionicons name="scan-outline" size={110} color={colors.textMuted} />
      </View>
      <Text style={[styles.muted, { textAlign: 'center', marginTop: 16 }]}>Kod QR nie działa w makiecie.</Text>
    </Screen>
  );
}

export function MoreScreen() {
  const items: Service[] = [
    { id: 'ustawienia', title: 'Ustawienia', icon: [{ name: 'cog-outline', color: colors.link }] },
    { id: 'pomoc', title: 'Pomoc', icon: [{ name: 'help-circle-outline', color: colors.link }] },
    { id: 'o-aplikacji', title: 'O aplikacji (makieta)', icon: [{ name: 'information-outline', color: colors.link }] },
  ];
  return (
    <Screen title="Więcej">
      <ServiceGroup items={items} onPress={notInMockup} />
    </Screen>
  );
}

function SearchBox(props: { value?: string; onChangeText?: (t: string) => void; onPress?: () => void }) {
  return (
    <Pressable style={styles.search} onPress={props.onPress} disabled={!props.onPress}>
      <Ionicons name="search" size={17} color={colors.textMuted} />
      <TextInput
        style={styles.searchInput}
        placeholder="Szukaj"
        placeholderTextColor={colors.textMuted}
        value={props.value}
        onChangeText={props.onChangeText}
        editable={!props.onPress}
        pointerEvents={props.onPress ? 'none' : 'auto'}
      />
    </Pressable>
  );
}

const styles = StyleSheet.create({
  actions: { flexDirection: 'row', justifyContent: 'flex-end', gap: 16, marginBottom: 10 },
  link: { color: colors.link, fontSize: 14, fontWeight: '600' },
  customize: { alignSelf: 'flex-end', marginTop: 12, marginRight: 4 },
  docPlaceholder: {
    aspectRatio: 1.6, borderRadius: radius.lg, borderWidth: 1.5, borderStyle: 'dashed',
    borderColor: colors.surfaceHigh, backgroundColor: colors.surface, alignItems: 'center', justifyContent: 'center', padding: 20,
  },
  docTitle: { color: colors.text, fontSize: 17, fontWeight: '700', marginTop: 10 },
  muted: { color: colors.textMuted, fontSize: 14 },
  search: {
    flexDirection: 'row', alignItems: 'center', backgroundColor: colors.search,
    borderRadius: 10, paddingHorizontal: 8, height: 36, marginHorizontal: 4,
  },
  searchInput: { flex: 1, color: colors.text, fontSize: 17, marginLeft: 6, paddingVertical: 0 },
  qrBox: {
    alignSelf: 'center', width: 220, height: 220, borderRadius: radius.lg, backgroundColor: colors.surface,
    alignItems: 'center', justifyContent: 'center', marginTop: 20,
  },
});
