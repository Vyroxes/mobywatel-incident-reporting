import { createContext, useContext, useEffect, useRef, useState, type PropsWithChildren } from 'react';
import { Platform, useColorScheme } from 'react-native';
import * as SecureStore from 'expo-secure-store';
import { palettes, type Palette, type ThemeScheme } from './theme';

export const THEME_LABELS = { light: 'Tryb jasny', dark: 'Tryb ciemny', system: 'Używaj ustawień urządzenia' } as const;
export type AppearanceMode = keyof typeof THEME_LABELS;

const STORAGE_KEY = 'app-appearance';
const AppearanceContext = createContext<{
  mode: AppearanceMode;
  scheme: ThemeScheme;
  selectMode: (mode: AppearanceMode) => Promise<void>;
}>({ mode: 'system', scheme: 'dark', selectMode: async () => {} });

export function AppearanceProvider({ children }: PropsWithChildren) {
  const [mode, setMode] = useState<AppearanceMode>('system');
  const systemScheme = useColorScheme();
  const selectionStarted = useRef(false);
  const scheme = mode === 'system' ? systemScheme ?? 'dark' : mode;

  useEffect(() => {
    let active = true;
    async function restore() {
      try {
        const stored = Platform.OS === 'web'
          ? localStorage.getItem(STORAGE_KEY)
          : await SecureStore.getItemAsync(STORAGE_KEY);
        if (active && !selectionStarted.current && (stored === 'light' || stored === 'dark' || stored === 'system')) {
          setMode(stored);
        }
      } catch {
        return;
      }
    }
    void restore();
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (Platform.OS === 'web' && typeof document !== 'undefined') {
      document.documentElement.style.colorScheme = scheme;
      document.body.style.backgroundColor = palettes[scheme].background;
    }
  }, [scheme]);

  async function selectMode(next: AppearanceMode) {
    selectionStarted.current = true;
    if (Platform.OS === 'web') localStorage.setItem(STORAGE_KEY, next);
    else await SecureStore.setItemAsync(STORAGE_KEY, next);
    setMode(next);
  }

  return <AppearanceContext.Provider value={{ mode, scheme, selectMode }}>{children}</AppearanceContext.Provider>;
}

export function useAppearance() {
  const appearance = useContext(AppearanceContext);
  return { ...appearance, colors: palettes[appearance.scheme] };
}

export function createThemedStyles<T>(createStyles: (colors: Palette) => T) {
  const sheets = { light: createStyles(palettes.light), dark: createStyles(palettes.dark) };
  return function useThemedStyles() {
    const appearance = useAppearance();
    return { ...appearance, styles: sheets[appearance.scheme] };
  };
}
