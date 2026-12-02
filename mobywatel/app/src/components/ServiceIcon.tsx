import { ComponentType } from 'react';
import { View } from 'react-native';
import { MaterialCommunityIcons } from '@expo/vector-icons';
import { useAppearance } from '../appearance';

export type GlyphName = keyof typeof MaterialCommunityIcons.glyphMap;

/**
 * Jedna warstwa ikony usługi: znak, kolor, rozmiar i przesunięcie od środka (w punktach pudełka 30×30).
 * Bez koloru warstwa jest „wycięciem” w kolorze tła pod ikoną; `ring` wycina wokół znaku kółko — jak plakietki w mObywatelu.
 */
export type Layer = { name: GlyphName; color?: string; size?: number; x?: number; y?: number; rotate?: number; ring?: boolean };

/** Ikona usługi: warstwy znaków albo własny rysunek (np. listki „Naruszenia środowiskowego”). */
export type IconSpec = Layer[] | ComponentType<{ size: number; background: string }>;

const BOX = 30;
const GLYPH = 28;

/** Ikona złożona z warstw (znak + plakietka albo wycięcia) albo własna, skalowana do `size`; `background` = kolor pod ikoną. */
export default function ServiceIcon({ icon, size = BOX, background }: { icon: IconSpec; size?: number; background?: string }) {
  const { colors } = useAppearance();
  const iconBackground = background ?? colors.surface;
  if (!Array.isArray(icon)) {
    const Custom = icon;
    return <Custom size={size} background={iconBackground} />;
  }
  const scale = size / BOX;
  return (
    <View style={{ width: size, height: size }}>
      {icon.map((layer, i) => <LayerView key={i} layer={layer} scale={scale} box={size} background={iconBackground} />)}
    </View>
  );
}

function LayerView({ layer, scale, box, background }: { layer: Layer; scale: number; box: number; background: string }) {
  const s = (layer.size ?? GLYPH) * scale;
  const ring = s * 0.84 + 3 * scale;
  return (
    <View
      style={{
        position: 'absolute', width: s, height: s, alignItems: 'center', justifyContent: 'center',
        left: (box - s) / 2 + (layer.x ?? 0) * scale,
        top: (box - s) / 2 + (layer.y ?? 0) * scale,
        transform: layer.rotate ? [{ rotate: `${layer.rotate}deg` }] : undefined,
      }}
    >
      {layer.ring && <View style={{ position: 'absolute', width: ring, height: ring, borderRadius: ring / 2, backgroundColor: background }} />}
      <MaterialCommunityIcons name={layer.name} size={s} color={layer.color ?? background} />
    </View>
  );
}
