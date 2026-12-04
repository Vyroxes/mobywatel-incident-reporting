import { useState, type ReactNode } from 'react';
import { Animated, Platform, Pressable, RefreshControl, StyleSheet, View, type NativeScrollEvent } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import Svg, { Path } from 'react-native-svg';
import { useLanguage } from '../language';
import { createThemedStyles } from '../appearance';
import { MockupBadge } from './Mockup';

type Props = {
  title: string;
  headerRight?: ReactNode;
  children: ReactNode;
  onBack?: () => void;
  largeTitle?: boolean;
  refreshing?: boolean;
  onRefresh?: () => void;
  scrollable?: boolean;
  headerHidden?: boolean;
  floatingAction?: (compact: boolean) => ReactNode;
};

export function BackArrow({ color }: { color: string }) {
  return (
    <Svg width={22} height={22} viewBox="0 0 24 24">
      <Path d="M20 12H5m0 0 7-7m-7 7 7 7" fill="none" stroke={color} strokeWidth={2.2}
        strokeLinecap="round" strokeLinejoin="round" />
    </Svg>
  );
}

export default function Screen({
  title, headerRight, children, onBack, largeTitle = true, refreshing, onRefresh, scrollable = true, headerHidden = false, floatingAction,
}: Props) {
  const { styles, colors } = useStyles();
  const { t } = useLanguage();
  const { top } = useSafeAreaInsets();
  const [scrollY] = useState(() => new Animated.Value(0));
  const [compact, setCompact] = useState(false);
  const [scrollHeight, setScrollHeight] = useState(0);
  const titleOpacity = scrollY.interpolate({ inputRange: [10, 52], outputRange: [0, 1], extrapolate: 'clamp' });
  const titleOffset = scrollY.interpolate({ inputRange: [10, 52], outputRange: [10, 0], extrapolate: 'clamp' });
  const bigOpacity = scrollY.interpolate({ inputRange: [0, 50], outputRange: [1, 0], extrapolate: 'clamp' });
  const collapses = !headerHidden && largeTitle && !onBack && scrollable;

  return (
    <View style={styles.root}>
      {!headerHidden && <View style={[styles.bar, { paddingTop: Platform.OS === 'web' ? 0 : top }]}>
        {onBack ? (
          <Pressable onPress={onBack} style={({ pressed }) => [styles.back, pressed && styles.pressed]}
            accessibilityRole="button" accessibilityLabel={t('Wstecz')}>
            <BackArrow color={colors.text} />
          </Pressable>
        ) : <MockupBadge />}
        <Animated.Text
          accessibilityRole={collapses ? undefined : 'header'}
          accessibilityElementsHidden={collapses}
          importantForAccessibility={collapses ? 'no' : 'auto'}
          numberOfLines={1}
          style={[styles.smallTitle, collapses && { opacity: titleOpacity, transform: [{ translateY: titleOffset }] }]}>
          {title}
        </Animated.Text>
        {headerRight && <View style={styles.right}>{headerRight}</View>}
      </View>}
      {scrollable ? (
        <Animated.ScrollView
          onLayout={floatingAction ? (event) => setScrollHeight(event.nativeEvent.layout.height) : undefined}
          contentContainerStyle={[styles.content, headerHidden && styles.insetResults,
            floatingAction && [styles.withAction, { minHeight: scrollHeight + 56 }]]}
          onScroll={Animated.event([{ nativeEvent: { contentOffset: { y: scrollY } } }], {
            useNativeDriver: Platform.OS !== 'web',
            listener: floatingAction ? (event) => setCompact((event.nativeEvent as NativeScrollEvent).contentOffset.y > 44) : undefined,
          })}
          scrollEventThrottle={16}
          showsVerticalScrollIndicator={false}
          keyboardShouldPersistTaps="handled"
          refreshControl={
            onRefresh ? <RefreshControl refreshing={!!refreshing} onRefresh={onRefresh} tintColor={colors.text} /> : undefined
          }>
          {collapses && <Animated.Text accessibilityRole="header" style={[styles.bigTitle, { opacity: bigOpacity }]}>{title}</Animated.Text>}
          {children}
        </Animated.ScrollView>
      ) : <View style={[styles.content, styles.fixed]}>{children}</View>}
      {floatingAction && <View pointerEvents="box-none" style={styles.floating}>{floatingAction(compact)}</View>}
    </View>
  );
}

const useStyles = createThemedStyles((colors) => StyleSheet.create({
  root: { flex: 1, backgroundColor: colors.background },
  bar: { flexDirection: 'row', alignItems: 'center', paddingHorizontal: 16, minHeight: 52, gap: 12, backgroundColor: colors.background },
  back: { width: 44, minHeight: 44, marginLeft: -8, alignItems: 'center', justifyContent: 'center', borderRadius: 12 },
  pressed: { backgroundColor: colors.surfaceHigh },
  smallTitle: { flex: 1, color: colors.text, fontSize: 16, lineHeight: 22, fontWeight: '700', includeFontPadding: false },
  right: { flexDirection: 'row', alignItems: 'center', gap: 3, marginRight: -11 },
  content: { paddingHorizontal: 16, paddingBottom: 26 },
  insetResults: { paddingTop: 12 },
  fixed: { flex: 1, paddingBottom: 0 },
  bigTitle: { color: colors.text, fontSize: 30, lineHeight: 36, fontWeight: '800', marginTop: 1, marginBottom: 16 },
  withAction: { paddingBottom: 76 },
  floating: { position: 'absolute', right: 16, bottom: 12 },
}));
