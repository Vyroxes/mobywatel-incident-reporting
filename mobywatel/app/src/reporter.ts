import { Platform } from 'react-native';
import * as SecureStore from 'expo-secure-store';
import * as Crypto from 'expo-crypto';

const KEY_NAME = 'reporter-key';
let cached: string | null = null;

/** SecureStore nie działa w przeglądarce (expo start --web); tam klucz leży w localStorage. */
const store = Platform.OS === 'web'
  ? {
      getItemAsync: async (k: string) => localStorage.getItem(k),
      setItemAsync: async (k: string, v: string) => localStorage.setItem(k, v),
    }
  : SecureStore;

/**
 * Anonimowy klucz tego telefonu. Backend przechowuje tylko jego skrót i po nim zwraca listę „moich zgłoszeń”.
 * Bez konta, imienia ani numeru telefonu.
 */
export async function reporterKey(): Promise<string> {
  if (cached) return cached;
  let key = await store.getItemAsync(KEY_NAME);
  if (!key) {
    key = `${Crypto.randomUUID()}-${Crypto.randomUUID()}`;
    await store.setItemAsync(KEY_NAME, key);
  }
  cached = key;
  return key;
}
