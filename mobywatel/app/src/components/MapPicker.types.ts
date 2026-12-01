import type { Coords } from '../coords';

/**
 * Wspólne propsy mapy z pinezką (`MapPicker.tsx` na telefonie, `MapPicker.web.tsx` w przeglądarce).
 * `center` przesuwa mapę (wynik wyszukiwania, GPS); dotknięcie mapy woła `onPick`, a mapy nie przesuwa.
 * Bez `onPick` mapa tylko pokazuje miejsce (np. w szczegółach zgłoszenia).
 */
export type MapPickerProps = {
  center: Coords;
  pin: Coords | null;
  onPick?: (coords: Coords) => void;
};
