import { createContext, useContext, useEffect, useRef, useState, type PropsWithChildren } from 'react';
import { Platform } from 'react-native';
import * as SecureStore from 'expo-secure-store';
import { translations } from './translations';

export const LANGUAGES = { pl: 'Polski', en: 'English', uk: 'Українська' } as const;
export type Language = keyof typeof LANGUAGES;

const STORAGE_KEY = 'app-language';
const LanguageContext = createContext<{
  language: Language;
  selectLanguage: (language: Language) => Promise<void>;
}>({ language: 'pl', selectLanguage: async () => {} });

export function LanguageProvider({ children }: PropsWithChildren) {
  const [language, setLanguage] = useState<Language>('pl');
  const selectionStarted = useRef(false);

  useEffect(() => {
    let active = true;
    async function restore() {
      try {
        const stored = Platform.OS === 'web'
          ? localStorage.getItem(STORAGE_KEY)
          : await SecureStore.getItemAsync(STORAGE_KEY);
        if (active && !selectionStarted.current && (stored === 'pl' || stored === 'en' || stored === 'uk')) {
          setLanguage(stored);
        }
      } catch {
        return;
      }
    }
    void restore();
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (Platform.OS === 'web' && typeof document !== 'undefined') document.documentElement.lang = language;
  }, [language]);

  async function selectLanguage(next: Language) {
    selectionStarted.current = true;
    if (Platform.OS === 'web') localStorage.setItem(STORAGE_KEY, next);
    else await SecureStore.setItemAsync(STORAGE_KEY, next);
    setLanguage(next);
  }

  return <LanguageContext.Provider value={{ language, selectLanguage }}>{children}</LanguageContext.Provider>;
}

export function useLanguage() {
  const { language, selectLanguage } = useContext(LanguageContext);
  function t(text: string): string {
    if (language === 'pl' || !Object.hasOwn(translations, text)) return text;
    return translations[text][language === 'en' ? 0 : 1];
  }
  return { language, selectLanguage, t };
}
