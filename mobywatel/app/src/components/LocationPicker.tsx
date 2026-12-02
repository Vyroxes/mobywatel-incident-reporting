import { useLanguage } from '../language';
import { useRef, useState } from 'react';
import { ActivityIndicator, Pressable, StyleSheet, Text, TextInput, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Ionicons } from '@expo/vector-icons';
import Screen from './Screen';
import './LocationPicker.css';
import MapPicker from './MapPicker';
import { Coords, formatCoords, parseCoords } from '../coords';
import { searchAddress } from '../geocode';
import { createThemedStyles } from '../appearance';
import { radius } from '../theme';

type Props = {
  initialCoords: Coords | null;
  saving: boolean;
  saveError: string | null;
  onCancel: () => void;
  onConfirm: (coords: Coords, address?: string) => void;
};

/** Środek mapy na start, nie pinezka. */
const KIELCE: Coords = { latitude: 50.8703, longitude: 20.6275 };

export default function LocationPicker({ initialCoords, saving, saveError, onCancel, onConfirm }: Props) {
  const { styles, colors, scheme } = useStyles();
  const { t } = useLanguage();
  const insets = useSafeAreaInsets();
  const [center, setCenter] = useState<Coords>(initialCoords ?? KIELCE);
  const [pin, setPin] = useState<Coords | null>(initialCoords);
  const [address, setAddress] = useState<string>();
  const [query, setQuery] = useState('');
  const [searchFocused, setSearchFocused] = useState(false);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState<string | null>(null);
  const selectionVersion = useRef(0);

  function place(coords: Coords, selectedAddress?: string) {
    setAddress(selectedAddress);
    setPin(coords);
    setCenter(coords);
    setMessage(null);
  }

  function pick(coords: Coords) {
    selectionVersion.current++;
    setAddress(undefined);
    setPin(coords);
    setMessage(null);
  }

  async function search() {
    const text = query.trim();
    if (!text || busy) return;
    const typed = parseCoords(text);
    if (typed) return place(typed);
    const version = selectionVersion.current;
    setBusy(true);
    const found = await searchAddress(text).catch(() => null);
    setBusy(false);
    if (version !== selectionVersion.current) return;
    if (found) place(found.coords, found.address);
    else setMessage('Nie znaleziono takiego adresu. Spróbuj inaczej albo postaw pinezkę na mapie.');
  }

  return (
    <View style={[StyleSheet.absoluteFill, styles.root]}>
      <Screen title={t("Miejsce zdarzenia")} backLabel={t("Wróć")} onBack={onCancel} largeTitle={false} scrollable={false}>
        <Text style={styles.lead}>
          {t('Postaw pinezkę na mapie albo wpisz współrzędne lub adres.')}
        </Text>

        <View style={[styles.search, searchFocused && styles.searchFocused]}>
          <Ionicons name="search" size={18} color={colors.textMuted} />
          <TextInput
            nativeID="incident-location-search"
            value={query}
            onChangeText={setQuery}
            onFocus={() => setSearchFocused(true)}
            onBlur={() => setSearchFocused(false)}
            onSubmitEditing={search}
            placeholder={t("Adres albo współrzędne, np. 53.4285, 14.5528")}
            placeholderTextColor={colors.textMuted}
            returnKeyType="search"
            keyboardAppearance={scheme}
            autoCorrect={false}
            style={styles.input}
            accessibilityLabel={t("Adres albo współrzędne")}
          />
          {busy ? (
            <ActivityIndicator color={colors.link} />
          ) : (
            <Pressable onPress={search} hitSlop={8} accessibilityRole="button">
              <Text style={styles.searchButton}>{t("Szukaj")}</Text>
            </Pressable>
          )}
        </View>
        {message && <Text style={styles.message}>{t(message)}</Text>}
        {saveError && <Text accessibilityRole="alert" style={styles.message}>{t(saveError)}</Text>}

        <View style={styles.map}>
          <MapPicker center={center} pin={pin} onPick={pick} />
        </View>
        <Text style={styles.coords}>{pin ? `${t('Pinezka')}: ${formatCoords(pin)}` : t('Dotknij mapy, aby postawić pinezkę.')}</Text>

        <Pressable
          onPress={() => pin && onConfirm(pin, address)}
          disabled={!pin || saving}
          style={({ pressed }) => [styles.button, (!pin || saving) && styles.disabled, pressed && styles.pressed, { marginBottom: insets.bottom + 12 }]}
          accessibilityRole="button"
          accessibilityState={{ disabled: !pin || saving }}
        >
          <Ionicons name="checkmark" size={18} color={colors.onPrimary} />
          <Text style={styles.buttonText}>{t('Potwierdź miejsce')}</Text>
        </Pressable>
      </Screen>
    </View>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  root: { backgroundColor: colors.background },
  lead: { color: colors.textSecondary, fontSize: 15, lineHeight: 20, marginHorizontal: 4, marginTop: 4 },
  search: {
    flexDirection: 'row', alignItems: 'center', gap: 8, backgroundColor: colors.search,
    borderRadius: radius.md, paddingHorizontal: 12, minHeight: 44, marginTop: 12, borderWidth: 1, borderColor: 'transparent',
  },
  searchFocused: { borderColor: colors.link },
  input: { flex: 1, minWidth: 0, color: colors.text, fontSize: 15, paddingVertical: 10, paddingHorizontal: 4 },
  searchButton: { color: colors.link, fontSize: 15, fontWeight: '600' },
  message: { color: colors.error, fontSize: 13, marginTop: 8, marginHorizontal: 4 },
  map: { flex: 1, minHeight: 220, marginTop: 12, borderRadius: radius.lg, overflow: 'hidden', backgroundColor: colors.surface },
  coords: { color: colors.textMuted, fontSize: 13, textAlign: 'center', marginTop: 8 },
  button: {
    flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 10, minHeight: 54,
    backgroundColor: colors.primary, borderRadius: 14, marginTop: 10,
  },
  buttonText: { color: colors.onPrimary, fontSize: 17, fontWeight: '700' },
  disabled: { opacity: 0.4 },
  pressed: { opacity: 0.75 },
}));
