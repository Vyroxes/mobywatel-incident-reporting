import Svg, { Path } from 'react-native-svg';

/** Zielony ikony „Naruszenie środowiskowe”. */
export const LEAF_GREEN = '#3DD677';

/**
 * Ikona „Naruszenie środowiskowe”: dwa pełne listki z zaokrąglonymi czubkami — mniejszy z przodu po lewej, większy
 * z tyłu po prawej — z płytkim wcięciem między nimi u góry, krótką szczeliną pośrodku i łodyżką w lewym dolnym rogu.
 */
export default function LeavesIcon({ size, background }: { size: number; background: string }) {
  return (
    <Svg width={size} height={size} viewBox="0 0 24 24">
      <Path d="M8 19.8C8.5 12 10 7 12.9 5.6C14.5 3.6 17.5 2.9 20 3Q22 3.1 22 5.4L22 13.5C22 17.5 20 18.6 17 19L8 19.8Z" fill={LEAF_GREEN} />
      <Path d="M7.6 17.8C4.5 15.5 2 12 2 4.6Q2 2 4.6 2.1C8 2.2 11.5 3 12.9 5.6C12.6 11.5 10.5 15 7.6 17.8Z" fill={LEAF_GREEN} />
      <Path d="M12.75 7.4Q12.6 9.3 11.95 11" stroke={background} strokeWidth={0.9} strokeLinecap="round" fill="none" />
      <Path d="M8.4 18.6L5.6 21.1" stroke={LEAF_GREEN} strokeWidth={1.8} strokeLinecap="round" />
    </Svg>
  );
}
