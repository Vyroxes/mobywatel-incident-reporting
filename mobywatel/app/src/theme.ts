const dark = {
  background: '#14191D',
  surface: '#252D32',
  surfaceHigh: '#353F45',
  bar: '#25282F',
  search: '#30383F',
  separator: '#3B414D',
  text: '#FFFFFF',
  textMuted: 'rgba(235,235,245,0.6)',
  textSecondary: 'rgba(235,235,245,0.82)',
  chevron: 'rgba(235,235,245,0.45)',
  link: '#7AD5FF',
  tabSelection: '#193D55',
  searchEntry: '#101318',
  tabInactive: 'rgba(255,255,255,0.8)',
  accent: '#E3243B',
  success: '#2FA463',
  primary: '#3B484F',
  onPrimary: '#FFFFFF',
  error: '#FF8A8A',
  hero: '#21433E',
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
  link: '#177E95',
  tabSelection: '#DDF3FA',
  searchEntry: '#E8EDF4',
  tabInactive: '#4C596B',
  accent: '#B61D35',
  success: '#1D7447',
  primary: '#DFE6E8',
  onPrimary: '#202B32',
  error: '#9E202F',
  hero: '#E1F2E6',
};

export const palettes = { light, dark };
export type Palette = typeof dark;
export type ThemeScheme = keyof typeof palettes;
export const radius = { md: 12, lg: 16 };
