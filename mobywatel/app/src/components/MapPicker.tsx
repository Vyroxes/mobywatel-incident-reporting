import { useEffect, useRef } from 'react';
import { StyleSheet } from 'react-native';
import MapView, { Marker, Region } from 'react-native-maps';
import type { Coords } from '../coords';
import type { MapPickerProps } from './MapPicker.types';

/** Ok. 2 km w pionie — widać ulice i okolicę. */
const SPAN = 0.02;
const region = (c: Coords): Region => ({ ...c, latitudeDelta: SPAN, longitudeDelta: SPAN });

/**
 * Mapa systemowa w aplikacji: Apple Maps na iOS, Google Maps na Androidzie (w Expo Go bez własnego klucza).
 * Dotknięcie stawia pinezkę, pinezkę można przeciągnąć. W przeglądarce działa `MapPicker.web.tsx` (Leaflet).
 */
export default function MapPicker({ center, pin, onPick }: MapPickerProps) {
  const map = useRef<MapView>(null);

  useEffect(() => {
    map.current?.animateToRegion(region(center), 400);
  }, [center]);

  return (
    <MapView
      ref={map}
      style={StyleSheet.absoluteFill}
      initialRegion={region(center)}
      onPress={onPick && ((e) => onPick(e.nativeEvent.coordinate))}
      toolbarEnabled={false}
    >
      {pin && (
        <Marker coordinate={pin} draggable={!!onPick} onDragEnd={onPick && ((e) => onPick(e.nativeEvent.coordinate))} />
      )}
    </MapView>
  );
}
