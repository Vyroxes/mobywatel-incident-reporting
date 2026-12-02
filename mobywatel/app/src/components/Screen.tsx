import { useLanguage } from '../language';
import { ReactNode, useState } from 'react';
import { Animated, Pressable, RefreshControl, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import Svg, { Path } from 'react-native-svg';
import { createThemedStyles } from '../appearance';
import { MockupBadge } from './Mockup';

type Props = {
  title: string;
  headerRight?: ReactNode;
  children: ReactNode;
  onBack?: () => void;
  /** Tekst obok strzałki wstecz, jak w iOS („< Usługi”). */
  backLabel?: string;
  /** `false`: tytuł tylko w pasku (od razu widoczny), bez dużego tytułu nad treścią. */
  largeTitle?: boolean;
  refreshing?: boolean;
  onRefresh?: () => void;
  /** `false`: treść bez przewijania (np. mapa, której gesty nie mogą walczyć z przewijaniem ekranu). */
  scrollable?: boolean;
};

/**
 * Ekran jak w mObywatelu: duży tytuł, który po przewinięciu zamienia się w mały na środku paska, a pasek dostaje tło.
 * Orzełek znajduje się w nagłówku (ekran główny) albo po prawej (ekran z powrotem).
 */
export default function Screen({
  title, headerRight, children, onBack, backLabel, largeTitle = true, refreshing, onRefresh, scrollable = true,
}: Props) {
  const { styles, colors } = useStyles();
  const { t } = useLanguage();
  const insets = useSafeAreaInsets();
  const [scrollY] = useState(() => new Animated.Value(0));
  const smallTitleOpacity = largeTitle ? scrollY.interpolate({ inputRange: [30, 60], outputRange: [0, 1], extrapolate: 'clamp' }) : 1;
  const barOpacity = scrollY.interpolate({ inputRange: [0, 20], outputRange: [0, 1], extrapolate: 'clamp' });

  return (
    <View style={{ flex: 1 }}>
      <View style={[styles.bar, { paddingTop: insets.top + 6 }]}>
        <Animated.View style={[StyleSheet.absoluteFill, styles.barBackground, { opacity: barOpacity }]} />
        <Animated.Text style={[styles.smallTitle, { top: insets.top + 6, opacity: smallTitleOpacity }]} numberOfLines={1}>
          {title}
        </Animated.Text>
        <View style={styles.left}>
          {onBack ? (
            <Pressable onPress={onBack} hitSlop={10} style={styles.back} accessibilityLabel={t("Wstecz")}>
              <Svg width={24} height={24} viewBox="0 0 24 24">
                <Path d="m14 4-8 8 8 8" fill="none" stroke={colors.link} strokeWidth={2.5} strokeLinecap="round" strokeLinejoin="round" />
              </Svg>
              {backLabel && <Text style={styles.backLabel}>{backLabel}</Text>}
            </Pressable>
          ) : (
            <MockupBadge />
          )}
        </View>
        <View style={styles.right}>
          {headerRight}
          {onBack && <MockupBadge />}
        </View>
      </View>
      {scrollable ? (
        <Animated.ScrollView
          contentContainerStyle={styles.content}
          onScroll={Animated.event([{ nativeEvent: { contentOffset: { y: scrollY } } }], { useNativeDriver: true })}
          scrollEventThrottle={16}
          keyboardShouldPersistTaps="handled"
          refreshControl={
            onRefresh ? <RefreshControl refreshing={!!refreshing} onRefresh={onRefresh} tintColor={colors.text} /> : undefined
          }
        >
          {largeTitle && <Text style={styles.bigTitle}>{title}</Text>}
          {children}
        </Animated.ScrollView>
      ) : (
        <View style={[styles.content, styles.fixed]}>{children}</View>
      )}
    </View>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  bar: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', paddingHorizontal: 16, paddingBottom: 8, minHeight: 44 },
  barBackground: { backgroundColor: colors.bar },
  left: { flexDirection: 'row', alignItems: 'center', minHeight: 30 },
  back: { flexDirection: 'row', alignItems: 'center', marginLeft: -8 },
  backLabel: { color: colors.link, fontSize: 17, lineHeight: 24, includeFontPadding: false },
  smallTitle: {
    position: 'absolute', left: 0, right: 0, paddingHorizontal: 92, lineHeight: 30,
    textAlign: 'center', color: colors.text, fontSize: 17, fontWeight: '600',
  },
  right: { flexDirection: 'row', alignItems: 'center', justifyContent: 'flex-end', gap: 14 },
  content: { paddingHorizontal: 12, paddingBottom: 32 },
  fixed: { flex: 1, paddingBottom: 0 },
  bigTitle: { color: colors.text, fontSize: 34, fontWeight: '800', marginTop: 4, marginBottom: 12, marginHorizontal: 4 },
}));
