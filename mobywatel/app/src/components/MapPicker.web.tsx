import { ComponentRef, useEffect, useRef } from 'react';
import { StyleSheet, View } from 'react-native';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import type { Coords } from '../coords';
import { colors } from '../theme';
import type { MapPickerProps } from './MapPicker.types';

const TILES = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png';
/** Sam tekst, bez odnośnika: klik w stopkę nie może wyprowadzić z aplikacji. */
const ATTRIBUTION = '© OpenStreetMap';
const ZOOM = 15;
const PIN = L.divIcon({
  className: '',
  iconSize: [32, 42],
  iconAnchor: [16, 42],
  html: `<svg width="32" height="42" viewBox="0 0 32 42" xmlns="http://www.w3.org/2000/svg">
    <path d="M16 41C16 41 30 25.5 30 15.5C30 7.5 23.7 1 16 1C8.3 1 2 7.5 2 15.5C2 25.5 16 41 16 41Z"
      fill="${colors.accent}" stroke="#fff" stroke-width="2"/>
    <circle cx="16" cy="15.5" r="5.5" fill="#fff"/>
  </svg>`,
});

const latLng = (c: Coords): L.LatLngTuple => [c.latitude, c.longitude];
const coords = (p: L.LatLng): Coords => ({ latitude: p.lat, longitude: p.lng });

/**
 * Mapa w przeglądarce: Leaflet z kafelkami OpenStreetMap, osadzony w widoku aplikacji (bez iframe i nowego okna).
 * Google Maps i Apple Maps w przeglądarce wymagają klucza i konta, dlatego na telefonie działa `MapPicker.tsx`.
 * Klik stawia pinezkę, pinezkę można przeciągnąć.
 */
export default function MapPicker({ center, pin, onPick }: MapPickerProps) {
  const host = useRef<ComponentRef<typeof View>>(null);
  const map = useRef<L.Map | null>(null);
  const marker = useRef<L.Marker | null>(null);
  const pick = useRef(onPick);

  useEffect(() => {
    pick.current = onPick;
  }, [onPick]);

  useEffect(() => {
    // react-native-web: ref widoku to element DOM.
    // Mapa tylko do podglądu nie przejmuje kółka myszy, żeby dało się przewijać ekran.
    const m = L.map(host.current as unknown as HTMLElement, { scrollWheelZoom: !!pick.current })
      .setView(latLng(center), ZOOM);
    m.attributionControl.setPrefix(false);
    L.tileLayer(TILES, { maxZoom: 19, attribution: ATTRIBUTION }).addTo(m);
    m.on('click', (e: L.LeafletMouseEvent) => pick.current?.(coords(e.latlng)));
    const resize = new ResizeObserver(() => m.invalidateSize());
    resize.observe(m.getContainer());
    map.current = m;
    return () => {
      resize.disconnect();
      m.remove();
      map.current = null;
      marker.current = null;
    };
    // Mapa powstaje raz; środek i pinezkę ustawiają efekty niżej.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  useEffect(() => {
    map.current?.setView(latLng(center), Math.max(map.current.getZoom(), ZOOM));
  }, [center]);

  useEffect(() => {
    const m = map.current;
    if (!m) return;
    if (!pin) {
      marker.current?.remove();
      marker.current = null;
    } else if (marker.current) {
      marker.current.setLatLng(latLng(pin));
    } else {
      marker.current = L.marker(latLng(pin), { icon: PIN, draggable: !!pick.current })
        .on('dragend', (e) => pick.current?.(coords((e.target as L.Marker).getLatLng())))
        .addTo(m);
    }
  }, [pin]);

  return <View ref={host} style={styles.map} />;
}

const styles = StyleSheet.create({
  // zIndex: 0 zamyka warstwy Leafleta (z-index do 1000) w mapie, żeby nie przykrywały okienek aplikacji.
  // Gesty dotykowe (touch-action) ustawia CSS Leafleta.
  map: { position: 'absolute', top: 0, right: 0, bottom: 0, left: 0, zIndex: 0 },
});
