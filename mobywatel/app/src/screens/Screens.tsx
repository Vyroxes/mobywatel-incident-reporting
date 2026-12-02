import { LANGUAGES, type Language, useLanguage } from '../language';
import { useState } from 'react';
import { Pressable, StyleSheet, Text, TextInput, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import Screen from '../components/Screen';
import '../components/LocationPicker.css';
import { SectionHeader, ServiceGroup, useMockupNotice } from '../components/List';
import { SECTIONS, Service } from '../services';
import { createThemedStyles, useAppearance, THEME_LABELS, type AppearanceMode } from '../appearance';
import { radius } from '../theme';

type OnService = { onService: (s: Service) => void };

function HeaderIcons() {
  const { colors } = useAppearance();
  const notInMockup = useMockupNotice();
  return (
    <>
      {(['chatbubble-ellipses-outline', 'mail-outline', 'notifications-outline'] as const).map((n) => (
        <Pressable key={n} onPress={notInMockup} hitSlop={6}>
          <Ionicons name={n} size={22} color={colors.text} />
        </Pressable>
      ))}
    </>
  );
}

export function DocumentsScreen() {
  const { styles, colors } = useStyles();
  const { t } = useLanguage();
  const notInMockup = useMockupNotice();
  return (
    <Screen title={t("Dokumenty")} headerRight={<HeaderIcons />}>
      <View style={styles.actions}>
        <Pressable onPress={notInMockup}><Text style={styles.link}>{t("Zarządzaj")}</Text></Pressable>
        <Pressable onPress={notInMockup}><Text style={styles.link}>{t("Dodaj")}</Text></Pressable>
      </View>
      <Pressable onPress={notInMockup} style={styles.docPlaceholder}>
        <Ionicons name="lock-closed-outline" size={28} color={colors.textMuted} />
        <Text style={styles.docTitle}>{t("Dokumenty niedostępne")}</Text>
        <Text style={styles.muted}>{t("W makiecie nie są wyświetlane żadne dokumenty.")}</Text>
      </Pressable>
    </Screen>
  );
}

export function ServicesScreen({ onService }: OnService) {
  const { styles } = useStyles();
  const { t } = useLanguage();
  const notInMockup = useMockupNotice();
  const [query, setQuery] = useState('');
  const term = query.trim().toLowerCase();
  const sections = term ? SECTIONS.map((section) => ({
    ...section,
    items: section.items.filter((service) => t(service.title).toLowerCase().includes(term)),
  })).filter((section) => section.items.length > 0) : SECTIONS;
  return (
    <Screen title={t("Usługi")}>
      <SearchBox value={query} onChangeText={setQuery} />
      <Pressable onPress={notInMockup} hitSlop={8} style={styles.customize}>
        <Text style={styles.link}>{t("Dostosuj widok")}</Text>
      </Pressable>
      {sections.length === 0 && <Text style={styles.noResults}>{t("Brak wyników")}</Text>}
      {sections.map((sec) => (
        <View key={sec.title}>
          <SectionHeader title={t(sec.title)} />
          <ServiceGroup items={sec.items} onPress={onService} />
        </View>
      ))}
    </Screen>
  );
}

export function SearchScreen({ onService }: OnService) {
  const { styles } = useStyles();
  const { t } = useLanguage();
  const [q, setQ] = useState('');
  const all = SECTIONS.flatMap((s) => s.items);
  const found = q.trim() ? all.filter((s) => t(s.title).toLowerCase().includes(q.trim().toLowerCase())) : [];
  return (
    <Screen title={t("Szukaj")}>
      <SearchBox value={q} onChangeText={setQ} />
      {q.trim() !== '' &&
        (found.length ? (
          <View style={{ marginTop: 14 }}>
            <ServiceGroup items={found} onPress={onService} />
          </View>
        ) : (
          <Text style={[styles.muted, { marginTop: 20, textAlign: 'center' }]}>{t("Brak wyników")}</Text>
        ))}
    </Screen>
  );
}

export function QrScreen() {
  const { styles, colors } = useStyles();
  const { t } = useLanguage();
  return (
    <Screen title={t("Kod QR")}>
      <View style={styles.qrBox}>
        <Ionicons name="scan-outline" size={110} color={colors.textMuted} />
      </View>
      <Text style={[styles.muted, { textAlign: 'center', marginTop: 16 }]}>{t("Kod QR nie działa w makiecie.")}</Text>
    </Screen>
  );
}

export function MoreScreen() {
  const { styles, colors, mode, selectMode } = useStyles();
  const { language, selectLanguage, t } = useLanguage();
  const notInMockup = useMockupNotice();
  const [settingsOpen, setSettingsOpen] = useState(false);
  const [saving, setSaving] = useState(false);
  const [saveError, setSaveError] = useState<string | null>(null);
  const items: Service[] = [
    { id: 'pomoc', title: 'Pomoc', icon: [{ name: 'help-circle-outline', color: colors.link }] },
    { id: 'o-aplikacji', title: 'O aplikacji (makieta)', icon: [{ name: 'information-outline', color: colors.link }] },
  ];

  async function savePreference(save: () => Promise<void>, errorMessage: string) {
    if (saving) return;
    setSaving(true);
    setSaveError(null);
    try {
      await save();
    } catch {
      setSaveError(errorMessage);
    } finally {
      setSaving(false);
    }
  }

  return (
    <Screen title={t("Więcej")}>
      <View style={styles.settings}>
        <Pressable style={styles.settingRow} onPress={() => setSettingsOpen((open) => !open)}
          accessibilityRole="button" accessibilityState={{ expanded: settingsOpen }}>
          <Ionicons name="cog-outline" size={22} color={colors.link} />
          <Text style={styles.settingLabel}>{t('Ustawienia')}</Text>
          <Ionicons name={settingsOpen ? 'chevron-up' : 'chevron-down'} size={17} color={colors.chevron} />
        </Pressable>
        {settingsOpen && <>
          <View style={styles.preferenceOptions} accessibilityRole="radiogroup" accessibilityLabel={t('Język aplikacji')}>
            <Text style={styles.muted}>{t('Język aplikacji')}</Text>
            {(Object.keys(LANGUAGES) as Language[]).map((option) => (
              <Pressable key={option} style={styles.settingRow}
                onPress={() => {
                  if (option !== language) void savePreference(() => selectLanguage(option), 'Nie udało się zapisać ustawienia języka.');
                }}
                disabled={saving} accessibilityRole="radio" accessibilityLanguage={option}
                accessibilityState={{ checked: option === language, disabled: saving }}>
                <Text style={styles.settingLabel}>{LANGUAGES[option]}</Text>
                {option === language && <Ionicons name="checkmark" size={20} color={colors.link} />}
              </Pressable>
            ))}
          </View>
          <View style={styles.preferenceOptions} accessibilityRole="radiogroup" accessibilityLabel={t('Wygląd')}>
            <Text style={styles.muted}>{t('Wygląd')}</Text>
            {(Object.keys(THEME_LABELS) as AppearanceMode[]).map((option) => (
              <Pressable key={option} style={styles.settingRow}
                onPress={() => {
                  if (option !== mode) void savePreference(() => selectMode(option), 'Nie udało się zapisać ustawienia wyglądu.');
                }}
                disabled={saving} accessibilityRole="radio"
                accessibilityState={{ checked: option === mode, disabled: saving }}>
                <Text style={styles.settingLabel}>{t(THEME_LABELS[option])}</Text>
                {option === mode && <Ionicons name="checkmark" size={20} color={colors.link} />}
              </Pressable>
            ))}
          </View>
          {saveError && <Text accessibilityRole="alert" style={styles.preferenceError}>{t(saveError)}</Text>}
        </>}
      </View>
      <ServiceGroup items={items} onPress={notInMockup} />
    </Screen>
  );
}

function SearchBox({ value, onChangeText }: { value: string; onChangeText: (text: string) => void }) {
  const { styles, colors, scheme } = useStyles();
  const { t } = useLanguage();
  const [focused, setFocused] = useState(false);
  return (
    <View style={[styles.search, focused && styles.searchFocused]}>
      <Ionicons name="search" size={17} color={colors.textMuted} />
      <TextInput
        nativeID="service-search"
        style={styles.searchInput}
        accessibilityLabel={t('Szukaj')}
        placeholder={focused ? '' : t('Szukaj')}
        placeholderTextColor={colors.textMuted}
        keyboardAppearance={scheme}
        value={value}
        onChangeText={onChangeText}
        onFocus={() => setFocused(true)}
        onBlur={() => setFocused(false)}
      />
    </View>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  settings: { backgroundColor: colors.surface, borderRadius: radius.lg, marginBottom: 12, paddingHorizontal: 16 },
  settingRow: { minHeight: 52, flexDirection: 'row', alignItems: 'center', gap: 12 },
  settingLabel: { flex: 1, color: colors.text, fontSize: 17, fontWeight: '600' },
  preferenceOptions: { borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: colors.separator, paddingVertical: 10 },
  preferenceError: { color: colors.error, fontSize: 14, marginBottom: 10 },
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
    borderRadius: 10, paddingHorizontal: 8, height: 36, marginHorizontal: 4, borderWidth: 1, borderColor: 'transparent',
  },
  searchFocused: { borderColor: colors.link },
  noResults: { color: colors.textMuted, fontSize: 14, marginTop: 20, textAlign: 'center' },
  searchInput: { flex: 1, minWidth: 0, color: colors.text, fontSize: 17, marginLeft: 6, paddingVertical: 0 },
  qrBox: {
    alignSelf: 'center', width: 220, height: 220, borderRadius: radius.lg, backgroundColor: colors.surface,
    alignItems: 'center', justifyContent: 'center', marginTop: 20,
  },
}));
