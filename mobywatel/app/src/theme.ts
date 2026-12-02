const dark = {
  background: '#17191D',
  surface: '#2A2F3A',
  surfaceHigh: '#363C49',
  bar: '#25282F',
  search: '#363B47',
  separator: '#3B414D',
  text: '#FFFFFF',
  textMuted: 'rgba(235,235,245,0.6)',
  textSecondary: 'rgba(235,235,245,0.82)',
  chevron: 'rgba(235,235,245,0.45)',
  link: '#79B5FF',
  tabActive: '#6FB6FF',
  tabInactive: 'rgba(255,255,255,0.8)',
  accent: '#E3243B',
  success: '#2FA463',
  primary: '#175FC1',
  onPrimary: '#FFFFFF',
  error: '#FF8A8A',
  hero: '#1D4630',
};

const light: typeof dark = {
  background: '#F3F5F8',
  surface: '#FFFFFF',
  surfaceHigh: '#E8EDF4',
  bar: '#FFFFFF',
  search: '#E8EDF4',
  separator: '#CFD6E1',
  text: '#172132',
  textMuted: '#4C596B',
  textSecondary: '#354358',
  chevron: '#59677C',
  link: '#1454A4',
  tabActive: '#1454A4',
  tabInactive: '#4C596B',
  accent: '#B61D35',
  success: '#1D7447',
  primary: '#1454A4',
  onPrimary: '#FFFFFF',
  error: '#9E202F',
  hero: '#E1F2E6',
};

export const palettes = { light, dark };
export type Palette = typeof dark;
export type ThemeScheme = keyof typeof palettes;
export const radius = { md: 12, lg: 16 };
