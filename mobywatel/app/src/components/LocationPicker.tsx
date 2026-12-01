import { useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, TextInput, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Ionicons } from '@expo/vector-icons';
import Screen from './Screen';
import MapPicker from './MapPicker';
import { Coords, formatCoords, parseCoords } from '../coords';
import { searchAddress } from '../geocode';
import { locate } from '../report';
import { colors, radius } from '../theme';

/** Dlaczego trzeba wskazać miejsce: zdjęcie z pliku bez metadanych albo aparat bez GPS. */
export type MissingLocation = 'no-exif' | 'no-gps';

type Props = {
  reason: MissingLocation;
  /** Ostatnia znana pozycja telefonu — tylko środek mapy na start, nie pinezka. */
  start: Coords | null;
  onCancel: () => void;
  onConfirm: (coords: Coords) => void;
};

const KIELCE: Coords = { latitude: 50.8703, longitude: 20.6275 };

const LEAD: Record<MissingLocation, string> = {
  'no-exif': 'Zdjęcie nie ma zapisanej lokalizacji. Użyj lokalizacji telefonu albo wskaż miejsce zdarzenia na mapie.',
  'no-gps': 'Nie udało się ustalić lokalizacji telefonu. Wskaż miejsce zdarzenia na mapie.',
};

/**
 * „Miejsce zdarzenia”: nakładka w aplikacji (nie nowe okno). Miejsce można ustalić GPS-em, wyszukać adres,
 * wpisać współrzędne albo postawić pinezkę na mapie; wysyłka dopiero po wskazaniu miejsca.
 */
export default function LocationPicker({ reason, start, onCancel, onConfirm }: Props) {
  const insets = useSafeAreaInsets();
  const [center, setCenter] = useState<Coords>(start ?? KIELCE);
  const [pin, setPin] = useState<Coords | null>(null);
  const [query, setQuery] = useState('');
  const [busy, setBusy] = useState<'gps' | 'search' | null>(null);
  const [message, setMessage] = useState<string | null>(null);

  function place(coords: Coords) {
    setPin(coords);
    setCenter(coords);
    setMessage(null);
  }

  function pick(coords: Coords) {
    setPin(coords);
    setMessage(null);
  }

  async function locateMe() {
    setBusy('gps');
    const here = await locate();
    setBusy(null);
    if (here) place(here);
    else setMessage('Nie udało się ustalić lokalizacji. Zezwól na nią w ustawieniach albo wskaż miejsce na mapie.');
  }

  async function search() {
    const text = query.trim();
    if (!text || busy) return;
    const typed = parseCoords(text);
    if (typed) return place(typed);
    setBusy('search');
    const found = await searchAddress(text).catch(() => null);
    setBusy(null);
    if (found) place(found);
    else setMessage('Nie znaleziono takiego adresu. Spróbuj inaczej albo postaw pinezkę na mapie.');
  }

  return (
    <View style={[StyleSheet.absoluteFill, styles.root]}>
      <Screen title="Miejsce zdarzenia" backLabel="Wróć" onBack={onCancel} largeTitle={false} scrollable={false}>
        <Text style={styles.lead}>{LEAD[reason]}</Text>

        <Pressable
          onPress={locateMe}
          disabled={busy !== null}
          style={({ pressed }) => [styles.locate, pressed && styles.pressed]}
          accessibilityRole="button"
        >
          {busy === 'gps' ? <ActivityIndicator color={colors.link} /> : <Ionicons name="locate" size={20} color={colors.link} />}
          <Text style={styles.locateText}>Użyj mojej lokalizacji</Text>
        </Pressable>

        <View style={styles.search}>
          <Ionicons name="search" size={18} color={colors.textMuted} />
          <TextInput
            value={query}
            onChangeText={setQuery}
            onSubmitEditing={search}
            placeholder="Adres albo współrzędne, np. 53.4285, 14.5528"
            placeholderTextColor={colors.textMuted}
            returnKeyType="search"
            autoCorrect={false}
            style={styles.input}
            accessibilityLabel="Adres albo współrzędne"
          />
          {busy === 'search' ? (
            <ActivityIndicator color={colors.link} />
          ) : (
            <Pressable onPress={search} hitSlop={8} accessibilityRole="button">
              <Text style={styles.searchButton}>Szukaj</Text>
            </Pressable>
          )}
        </View>
        {message && <Text style={styles.message}>{message}</Text>}

        <View style={styles.map}>
          <MapPicker center={center} pin={pin} onPick={pick} />
        </View>
        <Text style={styles.coords}>{pin ? `Pinezka: ${formatCoords(pin)}` : 'Dotknij mapy, aby postawić pinezkę.'}</Text>

        <Pressable
          onPress={() => pin && onConfirm(pin)}
          disabled={!pin}
          style={({ pressed }) => [styles.button, !pin && styles.disabled, pressed && styles.pressed, { marginBottom: insets.bottom + 12 }]}
          accessibilityRole="button"
          accessibilityState={{ disabled: !pin }}
        >
          <Ionicons name="send" size={18} color="#fff" />
          <Text style={styles.buttonText}>Wyślij zgłoszenie</Text>
        </Pressable>
      </Screen>
    </View>
  );
}

const styles = StyleSheet.create({
  root: { backgroundColor: colors.background },
  lead: { color: colors.textSecondary, fontSize: 15, lineHeight: 20, marginHorizontal: 4, marginTop: 4 },
  locate: {
    flexDirection: 'row', alignItems: 'center', gap: 8, alignSelf: 'flex-start',
    paddingVertical: 10, paddingHorizontal: 4, marginTop: 8,
  },
  locateText: { color: colors.link, fontSize: 16, fontWeight: '600' },
  search: {
    flexDirection: 'row', alignItems: 'center', gap: 8, backgroundColor: colors.search,
    borderRadius: radius.md, paddingHorizontal: 12, minHeight: 44,
  },
  input: { flex: 1, color: colors.text, fontSize: 15, paddingVertical: 10 },
  searchButton: { color: colors.link, fontSize: 15, fontWeight: '600' },
  message: { color: '#FF8A8A', fontSize: 13, marginTop: 8, marginHorizontal: 4 },
  map: { flex: 1, minHeight: 220, marginTop: 12, borderRadius: radius.lg, overflow: 'hidden', backgroundColor: colors.surface },
  coords: { color: colors.textMuted, fontSize: 13, textAlign: 'center', marginTop: 8 },
  button: {
    flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 10, minHeight: 54,
    backgroundColor: colors.link, borderRadius: 14, marginTop: 10,
  },
  buttonText: { color: '#fff', fontSize: 17, fontWeight: '700' },
  disabled: { opacity: 0.4 },
  pressed: { opacity: 0.75 },
});
