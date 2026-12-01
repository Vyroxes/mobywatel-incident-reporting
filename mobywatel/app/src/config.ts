import Constants from 'expo-constants';

const API_PORT = 3000;

/**
 * Adres backendu mObywatela (makieta serwer-guis), który w imieniu aplikacji woła API zgłoszeń.
 * 1. EXPO_PUBLIC_API_URL (np. w pliku app/.env) — gdy stoi gdzie indziej.
 * 2. W trybie deweloperskim: ten sam komputer, z którego Expo serwuje aplikację (port 3000).
 */
export function apiUrl(): string {
  const fromEnv = process.env.EXPO_PUBLIC_API_URL;
  if (fromEnv) return fromEnv.replace(/\/$/, '');

  const host = Constants.expoConfig?.hostUri?.split(':')[0];
  return `http://${host ?? 'localhost'}:${API_PORT}`;
}
