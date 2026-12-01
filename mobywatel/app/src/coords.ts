/**
 * Współrzędne miejsca zdarzenia (WGS84, stopnie dziesiętne) i skąd je brać:
 * z metadanych EXIF zdjęcia albo z tekstu wpisanego przez użytkownika.
 * Bez importów React Native, żeby dało się to sprawdzić zwykłym Node.
 */
export type Coords = { latitude: number; longitude: number };

/** Współrzędne w zakresie i różne od (0, 0) — aparaty bez GPS potrafią zapisać zera. */
export function validCoords(latitude: number, longitude: number): Coords | null {
  const inRange = Number.isFinite(latitude) && Number.isFinite(longitude)
    && Math.abs(latitude) <= 90 && Math.abs(longitude) <= 180;
  return inRange && !(latitude === 0 && longitude === 0) ? { latitude, longitude } : null;
}

export function formatCoords({ latitude, longitude }: Coords): string {
  return `${latitude.toFixed(6)}, ${longitude.toFixed(6)}`;
}

const NUMBER = '(-?\\d{1,3}(?:[.,]\\d+)?)';
const COORDS_TEXT = new RegExp(`^\\s*${NUMBER}\\s*[,;\\s]\\s*${NUMBER}\\s*$`);

/** „50.866, 20.628”, „50,866 20,628”, „50.866;20.628” → współrzędne; adres albo bzdura → null. */
export function parseCoords(text: string): Coords | null {
  const match = COORDS_TEXT.exec(text);
  return match ? validCoords(decimal(match[1]), decimal(match[2])) : null;
}

const decimal = (value: string) => Number(value.replace(',', '.'));

/**
 * EXIF z expo-image-picker (iOS, Android). iOS podaje stopnie bez znaku i półkulę w `GPSLatitudeRef` (N/S) i `GPSLongitudeRef` (E/W),
 * Android stopnie już ze znakiem i też `Ref` — dlatego znak bierzemy z `Ref`, a gdy go nie ma, z samej liczby.
 */
export function coordsFromExif(exif: Record<string, unknown> | null | undefined): Coords | null {
  if (!exif) return null;
  const latitude = signed(exif.GPSLatitude, exif.GPSLatitudeRef, 'S');
  const longitude = signed(exif.GPSLongitude, exif.GPSLongitudeRef, 'W');
  return latitude === null || longitude === null ? null : validCoords(latitude, longitude);
}

function signed(value: unknown, ref: unknown, negativeRef: string): number | null {
  const degrees = typeof value === 'number' ? value : typeof value === 'string' ? Number(value) : NaN;
  if (!Number.isFinite(degrees)) return null;
  if (typeof ref !== 'string' || ref === '') return degrees;
  return ref.toUpperCase().startsWith(negativeRef) ? -Math.abs(degrees) : Math.abs(degrees);
}

/** Blok EXIF (APP1) leży na początku pliku i ma najwyżej 64 KB — nie dekodujemy całego zdjęcia. */
const HEAD_BASE64_CHARS = 128 * 1024;
const SOI = 0xffd8;
const APP1 = 0xffe1;
const SOS = 0xffda;
const EXIF_SIGNATURE = [0x45, 0x78, 0x69, 0x66, 0x00, 0x00]; // „Exif\0\0”
const LITTLE_ENDIAN = 0x4949; // „II”
const TIFF_MAGIC = 42;
const GPS_IFD_POINTER = 0x8825;
const GPS_LATITUDE_REF = 1;
const GPS_LATITUDE = 2;
const GPS_LONGITUDE_REF = 3;
const GPS_LONGITUDE = 4;

/**
 * GPS z bajtów JPEG (base64). W przeglądarce picker oddaje surowy plik, ale bez pola `exif`, więc czytamy je sami:
 * segment APP1 „Exif” → nagłówek TIFF → IFD0 → wskaźnik GPS → szerokość i długość (3 × RATIONAL) z półkulą.
 * Inny format niż JPEG, brak GPS albo uszkodzony plik → null.
 */
export function coordsFromJpeg(base64: string): Coords | null {
  try {
    const bytes = headBytes(base64);
    const tiff = exifTiffStart(bytes);
    return tiff < 0 ? null : gpsCoords(new DataView(bytes.buffer), tiff);
  } catch {
    return null;
  }
}

function headBytes(base64: string): Uint8Array {
  const data = base64.replace(/^data:[^,]*,/, '');
  const head = data.slice(0, HEAD_BASE64_CHARS - (HEAD_BASE64_CHARS % 4));
  return Uint8Array.from(atob(head), (char) => char.charCodeAt(0));
}

/** Pozycja nagłówka TIFF wewnątrz segmentu APP1 „Exif” albo -1. */
function exifTiffStart(bytes: Uint8Array): number {
  const view = new DataView(bytes.buffer);
  if (view.getUint16(0) !== SOI) return -1;
  for (let offset = 2; offset + 4 <= bytes.length;) {
    const marker = view.getUint16(offset);
    if ((marker & 0xff00) !== 0xff00 || marker === SOS) return -1;
    if (marker === APP1 && EXIF_SIGNATURE.every((b, i) => bytes[offset + 4 + i] === b)) return offset + 10;
    offset += 2 + view.getUint16(offset + 2);
  }
  return -1;
}

function gpsCoords(view: DataView, tiff: number): Coords | null {
  const little = view.getUint16(tiff) === LITTLE_ENDIAN;
  if (view.getUint16(tiff + 2, little) !== TIFF_MAGIC) return null;
  const pointer = entryOffset(view, tiff + view.getUint32(tiff + 4, little), GPS_IFD_POINTER, little);
  if (pointer < 0) return null;
  const gps = tiff + view.getUint32(pointer + 8, little);
  const latitude = degrees(view, tiff, gps, GPS_LATITUDE, GPS_LATITUDE_REF, 'S', little);
  const longitude = degrees(view, tiff, gps, GPS_LONGITUDE, GPS_LONGITUDE_REF, 'W', little);
  return latitude === null || longitude === null ? null : validCoords(latitude, longitude);
}

/** Pozycja 12-bajtowego wpisu o danym tagu w katalogu IFD albo -1. */
function entryOffset(view: DataView, ifd: number, tag: number, little: boolean): number {
  const count = view.getUint16(ifd, little);
  for (let i = 0; i < count; i++) {
    const entry = ifd + 2 + i * 12;
    if (view.getUint16(entry, little) === tag) return entry;
  }
  return -1;
}

function degrees(view: DataView, tiff: number, gps: number, tag: number, refTag: number, negativeRef: string, little: boolean) {
  const entry = entryOffset(view, gps, tag, little);
  if (entry < 0) return null;
  const values = tiff + view.getUint32(entry + 8, little);
  const [d, m, s] = [0, 1, 2].map((i) => rational(view, values + i * 8, little));
  const refEntry = entryOffset(view, gps, refTag, little);
  const ref = refEntry < 0 ? '' : String.fromCharCode(view.getUint8(refEntry + 8));
  const value = d + m / 60 + s / 3600;
  return ref.toUpperCase() === negativeRef ? -value : value;
}

function rational(view: DataView, offset: number, little: boolean): number {
  const denominator = view.getUint32(offset + 4, little);
  return denominator === 0 ? 0 : view.getUint32(offset, little) / denominator;
}
