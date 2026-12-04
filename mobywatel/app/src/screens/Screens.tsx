import { useEffect, useRef, useState, type ComponentRef } from 'react';
import { Animated, Platform, Pressable, StyleSheet, Text, TextInput, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Ionicons } from '@expo/vector-icons';
import { LANGUAGES, type Language, useLanguage } from '../language';
import Screen, { BackArrow } from '../components/Screen';
import Svg, { Path } from 'react-native-svg';
import ServiceIcon from '../components/ServiceIcon';
import { MockupBadge } from '../components/Mockup';
import '../components/LocationPicker.css';
import { SectionHeader, ServiceGroup } from '../components/List';
import { SECTIONS, type Service } from '../services';
import { createThemedStyles, THEME_LABELS, type AppearanceMode } from '../appearance';
import { radius } from '../theme';

const MORE_INSET = 14;
const MORE_ICON_SIZE = 20;
const MORE_ICON_GAP = 12;

type OnService = { onService: (service: Service) => void };
export type Preference = 'appearance' | 'language';
const SERVICES = SECTIONS.flatMap((section) => section.items);
const FEATURED = ['sprawdz-oc', 'zagrozenia-zdrowia', 'odyseusz', 'pwz'];
const POPULAR = ['zastrzez-pesel', 'recepty', 'zalatw-sprawe', 'punkty-karne'];

function HeaderIcons() {
  const { styles, colors } = useStyles();
  const { t } = useLanguage();
  const icons = [
    ['chatbubbles-outline', 'Pomoc'],
    ['mail-unread-outline', 'Wiadomości'],
    ['notifications-outline', 'Powiadomienia'],
  ] as const;
  return icons.map(([name, label]) => (
    <Pressable key={name} style={styles.tool} accessibilityRole="button" accessibilityLabel={t(label)}>
      <Ionicons name={name} size={19} color={colors.textSecondary} />
    </Pressable>
  ));
}

function AddDocumentButton({ compact }: { compact: boolean }) {
  const { styles } = useStyles();
  const { t } = useLanguage();
  const progress = useRef(new Animated.Value(compact ? 1 : 0)).current;
  useEffect(() => {
    const animation = Animated.timing(progress, { toValue: compact ? 1 : 0, duration: 180, useNativeDriver: false });
    animation.start();
    return () => animation.stop();
  }, [compact, progress]);
  return (
    <Animated.View style={[styles.addButton, {
      width: progress.interpolate({ inputRange: [0, 1], outputRange: [176, 48] }),
    }]}>
      <Pressable style={styles.addInner} accessibilityRole="button" accessibilityLabel={t('Dodaj dokument')}>
        <Svg width={22} height={22} viewBox="0 0 24 24" style={styles.addIcon}>
          <Path d="M5 12h14M12 5v14" fill="none" stroke="#000000" strokeWidth={1.8} strokeLinecap="round" />
        </Svg>
        <Animated.Text numberOfLines={1} style={[styles.addLabel, {
          opacity: progress.interpolate({ inputRange: [0, 0.6, 1], outputRange: [1, 0, 0] }),
        }]}>{t('Dodaj dokument')}</Animated.Text>
      </Pressable>
    </Animated.View>
  );
}

export function DocumentsScreen() {
  const { styles } = useStyles();
  const { t } = useLanguage();
  return (
    <Screen title={t('Dokumenty')} headerRight={<HeaderIcons />}
      floatingAction={(compact) => <AddDocumentButton compact={compact} />}>
      <Pressable accessibilityRole="button" accessibilityLabel={t('mDowód')}
        style={({ pressed }) => [styles.document, pressed && styles.pressed]}>
        <Text style={styles.docTitle}>{t('mDowód')}</Text>
        <MockupBadge document />
      </Pressable>
      <Pressable style={styles.manage} accessibilityRole="button" accessibilityLabel={t('Zarządzaj')}>
        <Text style={styles.link}>{t('Zarządzaj')}</Text>
      </Pressable>
    </Screen>
  );
}

export function ServicesScreen({ onService }: OnService) {
  const { styles } = useStyles();
  const { t } = useLanguage();
  return (
    <Screen title={t('Usługi')}>
      <Pressable style={styles.customize} accessibilityRole="button">
        <Text style={styles.link}>{t('Dostosuj widok')}</Text>
      </Pressable>
      {SECTIONS.map((section) => (
        <View key={section.title}>
          <SectionHeader title={t(section.title)} />
          <ServiceGroup items={section.items} onPress={onService} separate />
        </View>
      ))}
    </Screen>
  );
}

const searchKey = (text: string) => text.toLowerCase().replace(/ł/g, 'l').normalize('NFD').replace(/\p{M}/gu, '');

export function SearchScreen({ onService, active, onActiveChange, query, onQueryChange }: OnService & {
  active: boolean; onActiveChange: (value: boolean) => void;
  query: string; onQueryChange: (value: string) => void;
}) {
  const { styles, colors, scheme } = useStyles();
  const { t } = useLanguage();
  const term = searchKey(query.trim());
  const found = term.length >= 3 ? SERVICES.filter((service) =>
    searchKey(t(service.title)).includes(term)
      || (service.id === 'jakosc-powietrza' && searchKey(t('Środowisko')).startsWith(term))) : [];
  const featured = FEATURED.flatMap((id) => SERVICES.filter((service) => service.id === id));
  const popular = POPULAR.flatMap((id) => SERVICES.filter((service) => service.id === id));
  const inputRef = useRef<ComponentRef<typeof TextInput>>(null);
  const [focused, setFocused] = useState(false);
  const insets = useSafeAreaInsets();

  function closeSearch() {
    onQueryChange('');
    onActiveChange(false);
  }

  return active ? (
    <View style={styles.searchPage}>
      <View style={[styles.searchHeader, focused && { borderBottomColor: colors.link }, Platform.OS !== 'web' && { paddingTop: insets.top }]}>
        <Pressable onPress={closeSearch} style={styles.tool} accessibilityRole="button" accessibilityLabel={t('Wstecz')}>
          <BackArrow color={colors.text} />
        </Pressable>
        <TextInput ref={inputRef} autoFocus nativeID="service-search" value={query} onChangeText={onQueryChange}
          placeholder={t('Szukaj w aplikacji')} placeholderTextColor={colors.textMuted}
          onFocus={() => setFocused(true)} onBlur={() => setFocused(false)}
          returnKeyType="search" keyboardAppearance={scheme} style={styles.searchInput}
          accessibilityLabel={t('Szukaj w aplikacji')} autoCorrect={false} />
        {query !== '' && <Pressable onPress={() => { onQueryChange(''); inputRef.current?.focus(); }} style={styles.tool}
          accessibilityRole="button" accessibilityLabel={t('Wyczyść wyszukiwanie')}>
          <Ionicons name="close" size={22} color={colors.text} />
        </Pressable>}
      </View>
      {found.length > 0 ? (
        <Screen title={t('Wyniki wyszukiwania')} headerHidden>
          <ServiceGroup items={found} onPress={(service) => { inputRef.current?.blur(); onService(service); }} subtitle={t('Usługa')} />
        </Screen>
      ) : term !== '' && (
        <View style={styles.emptySearch} accessibilityLiveRegion="polite">
          <Text style={styles.heading}>{t('Brak wyników')}</Text>
          <Text style={styles.muted}>{t('Spróbuj wyszukać ponownie.')}</Text>
        </View>
      )}
    </View>
  ) : (
    <Screen title={t('Szukaj')}>
      <Pressable onPress={() => onActiveChange(true)} style={styles.searchTrigger} accessibilityRole="button" accessibilityLabel={t('Szukaj w aplikacji')}>
        <Ionicons name="search" size={20} color={colors.textMuted} />
        <Text style={styles.muted}>{t('Szukaj w aplikacji')}</Text>
      </Pressable>
      <SectionHeader title={t('Nowości')} />
      <View style={styles.featured}>
        {featured.map((service) => (
          <Pressable key={service.id} onPress={() => onService(service)} style={styles.featuredItem} accessibilityRole="button">
            <View style={styles.featuredIcon}><ServiceIcon icon={service.icon} size={24} /></View>
            <Text style={styles.featuredLabel}>{t(service.title)}</Text>
          </Pressable>
        ))}
      </View>
      <SectionHeader title={t('Popularne')} />
      <ServiceGroup items={popular} onPress={onService} showIcons={false} />
    </Screen>
  );
}

const qrActions = [
  ['scan-outline', 'Zeskanuj kod QR', 'Zaloguj się do usługi lub potwierdź swój dokument.'],
  ['qr-code-outline', 'Pokaż kod QR', 'Sprawdź cyfrowy dokument drugiej osoby.'],
  ['document-text-outline', 'Zeskanuj kod QR do podpisu kwalifikowanego', 'Użyj kodu ze strony dostawcy podpisu.'],
] as const;

export function QrScreen() {
  const { styles, colors } = useStyles();
  const { t } = useLanguage();
  return (
    <Screen title={t('Kod QR')}>
      <Text style={styles.intro}>{t('Dzięki tej funkcji zalogujesz się do usług w internecie i potwierdzisz cyfrowe dokumenty – zarówno swoje, jak i drugiej osoby.')}</Text>
      {qrActions.map(([icon, title, description]) => (
        <Pressable key={title} style={({ pressed }) => [styles.qrRow, pressed && styles.pressed]}
          accessibilityRole="button" accessibilityLabel={t(title)}>
          <Ionicons name={icon} size={24} color={colors.text} />
          <View style={styles.qrCopy}>
            <Text style={styles.optionLabel}>{t(title)}</Text>
            <Text style={styles.qrDescription}>{t(description)}</Text>
          </View>
          <Ionicons name="chevron-forward" size={17} color={colors.text} />
        </Pressable>
      ))}
    </Screen>
  );
}

const moreSections = [
  ['Twoje dane', [
    ['contact', 'Dane kontaktowe', 'person-circle-outline'],
    ['address', 'Dane zameldowania', 'home-outline'],
    ['passport', 'Dane paszportu', 'id-card-outline'],
  ]],
  ['Ustawienia', [
    ['password', 'Zmień hasło', 'key-outline'],
    ['biometrics', 'Logowanie biometryczne', 'finger-print-outline'],
    ['notifications', 'Powiadomienia', 'notifications-outline'],
    ['appearance', 'Wygląd', 'color-palette-outline'],
    ['language', 'Język aplikacji', 'language-outline'],
    ['certificates', 'Wydane certyfikaty', 'ribbon-outline'],
  ]],
  ['Pozostałe', [
    ['history', 'Historia aktywności', 'time-outline'],
    ['about', 'O aplikacji', 'information-circle-outline'],
    ['help', 'Pomoc techniczna', 'help-circle-outline'],
    ['rate', 'Oceń aplikację', 'star-outline'],
    ['idea', 'Zgłoś pomysł', 'bulb-outline'],
    ['deactivate', 'Dezaktywuj aplikację', 'trash-outline'],
  ]],
] as const;

export function MoreScreen({ onPreference }: { onPreference: (preference: Preference) => void }) {
  const { styles, colors } = useStyles();
  const { t } = useLanguage();
  return (
    <Screen title={t('Więcej')}>
      {moreSections.map(([title, entries]) => (
        <View key={title}>
          <SectionHeader title={t(title)} />
          <View style={styles.group}>
            {entries.map(([key, label, icon], index) => (
              <View key={key}>
                {index > 0 && <View style={styles.insetDivider} />}
                <Pressable style={({ pressed }) => [styles.option, styles.moreOption, pressed && styles.pressed]}
                  onPress={key === 'appearance' || key === 'language' ? () => onPreference(key) : undefined}
                  accessibilityRole="button" accessibilityLabel={t(label)}>
                  <Ionicons name={icon} size={MORE_ICON_SIZE} color={colors.textSecondary} />
                  <Text style={styles.optionLabel}>{t(label)}</Text>
                  <Ionicons name="chevron-forward" size={17} color={colors.text} />
                </Pressable>
              </View>
            ))}
          </View>
        </View>
      ))}
      <Pressable style={styles.manage} accessibilityRole="button">
        <Ionicons name="log-out-outline" size={20} color={colors.link} />
        <Text style={styles.link}>{t('Wyloguj się')}</Text>
      </Pressable>
    </Screen>
  );
}

export function PreferenceScreen({ preference, onBack }: { preference: Preference; onBack: () => void }) {
  const { styles, colors, mode, selectMode } = useStyles();
  const { language, selectLanguage, t } = useLanguage();
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState(false);
  const isLanguage = preference === 'language';
  const options = isLanguage
    ? (Object.keys(LANGUAGES) as Language[]).map((value) => ({ value, label: LANGUAGES[value], selected: value === language,
        save: () => selectLanguage(value), description: undefined }))
    : (Object.keys(THEME_LABELS) as AppearanceMode[]).map((value) => ({ value, label: t(THEME_LABELS[value]),
        selected: value === mode, save: () => selectMode(value),
        description: value === 'system' ? t('Tryby jasny i ciemny będą się włączać zgodnie z ustawieniami urządzenia.') : undefined }));

  async function save(change: () => Promise<void>) {
    setSaving(true);
    setError(false);
    try {
      await change();
    } catch {
      setError(true);
    } finally {
      setSaving(false);
    }
  }

  return (
    <Screen title={t(isLanguage ? 'Język aplikacji' : 'Wygląd')} onBack={onBack} largeTitle={false}>
      <SectionHeader title={t(isLanguage ? 'Wybierz język' : 'Kolorystyka')} />
      <View style={styles.group} accessibilityRole="radiogroup">
        {options.map(({ value, label, selected, save: change, description }, index) => (
          <Pressable key={value} onPress={() => { if (!selected) void save(change); }}
            disabled={saving} accessibilityRole="radio" accessibilityLabel={label} aria-checked={selected} accessibilityState={{ checked: selected, disabled: saving }}
            style={({ pressed }) => [styles.option, index > 0 && styles.separated, pressed && styles.pressed]}>
            <Ionicons name={selected ? 'radio-button-on' : 'radio-button-off'} size={22}
              color={selected ? colors.link : colors.textMuted} />
            <View style={styles.qrCopy}>
              <Text style={styles.optionLabel}>{label}</Text>
              {description && <Text style={styles.muted}>{description}</Text>}
            </View>
          </Pressable>
        ))}
      </View>
      {error && <Text accessibilityRole="alert" style={styles.error}>{t(isLanguage
        ? 'Nie udało się zapisać ustawienia języka.' : 'Nie udało się zapisać ustawienia wyglądu.')}</Text>}
    </Screen>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  tool: { minWidth: 38, minHeight: 44, alignItems: 'center', justifyContent: 'center' },
  document: { flexDirection: 'row', alignItems: 'flex-start', gap: 12, backgroundColor: '#0758CB',
    borderRadius: radius.lg, padding: 18, minHeight: 198, borderWidth: 1, borderColor: '#FFFFFF33' },
  docTitle: { flex: 1, color: '#FFFFFF', fontSize: 20, fontWeight: '700' },
  manage: { alignSelf: 'flex-start', flexDirection: 'row', alignItems: 'center', gap: 8, minHeight: 46, marginTop: 8 },
  link: { color: colors.link, fontSize: 14, fontWeight: '700' },
  addButton: { backgroundColor: colors.link, borderRadius: 16, overflow: 'hidden' },
  addInner: { height: 48, flexDirection: 'row', alignItems: 'center', paddingHorizontal: 13, gap: 7 },
  addIcon: { flexShrink: 0 },
  addLabel: { color: '#000000', fontSize: 14, lineHeight: 20, fontWeight: '700', includeFontPadding: false, flexShrink: 1 },
  customize: { alignSelf: 'flex-end', minHeight: 34, justifyContent: 'center' },
  heading: { color: colors.text, fontSize: 18, fontWeight: '800' },
  muted: { color: colors.textMuted, fontSize: 14, lineHeight: 20 },
  intro: { color: colors.text, fontSize: 15, lineHeight: 22, marginBottom: 17 },
  group: { backgroundColor: colors.surface, borderRadius: radius.lg, overflow: 'hidden' },
  option: { minHeight: 55, flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 11, paddingHorizontal: 14 },
  moreOption: { paddingVertical: 20, paddingHorizontal: MORE_INSET, gap: MORE_ICON_GAP },
  insetDivider: { height: StyleSheet.hairlineWidth, marginLeft: MORE_INSET + MORE_ICON_SIZE + MORE_ICON_GAP,
    marginRight: MORE_INSET, backgroundColor: colors.separator },
  separated: { borderTopWidth: StyleSheet.hairlineWidth, borderTopColor: colors.separator },
  optionLabel: { color: colors.text, fontSize: 15, fontWeight: '600', flexShrink: 1, flexGrow: 1 },
  qrRow: { minHeight: 70, flexDirection: 'row', gap: 13, alignItems: 'center', padding: 14, borderRadius: radius.lg,
    marginBottom: 8, backgroundColor: colors.surface },
  qrDescription: { color: colors.text, fontSize: 14, lineHeight: 20 },
  qrCopy: { flex: 1, gap: 4 },
  pressed: { opacity: 0.76 },
  searchPage: { flex: 1, backgroundColor: colors.background },
  searchHeader: { flexDirection: 'row', alignItems: 'center', gap: 8, minHeight: 52, paddingHorizontal: 8,
    borderBottomWidth: StyleSheet.hairlineWidth, borderBottomColor: colors.separator },
  searchTrigger: { minHeight: 46, paddingHorizontal: 12, gap: 10, flexDirection: 'row', alignItems: 'center',
    backgroundColor: colors.searchEntry, borderRadius: 23 },
  searchInput: { flex: 1, minWidth: 0, color: colors.text, fontSize: 16, paddingHorizontal: 3, paddingVertical: 10 },
  emptySearch: { flex: 1, justifyContent: 'center', alignItems: 'center', gap: 7, padding: 20 },
  featured: { flexDirection: 'row', alignItems: 'flex-start', justifyContent: 'flex-start', gap: 5 },
  featuredItem: { width: '21%', maxWidth: 69, alignItems: 'center', gap: 5 },
  featuredIcon: { width: 44, height: 44, borderRadius: 14, backgroundColor: colors.surface, justifyContent: 'center', alignItems: 'center' },
  featuredLabel: { width: '100%', textAlign: 'center', color: colors.text, fontSize: 10, fontWeight: '600' },
  error: { color: colors.error, marginTop: 12, fontSize: 14 },
}));
