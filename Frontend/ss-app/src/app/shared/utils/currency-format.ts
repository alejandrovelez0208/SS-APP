const COP_LOCALE = 'es-CO';
const MAX_COP_DIGITS = 10;

const copGroupFormatter = new Intl.NumberFormat(COP_LOCALE, {
  maximumFractionDigits: 0,
});

/** Extrae solo digitos, quita ceros a la izquierda y limita el tamano. */
export function cleanCopDigits(raw: string): string {
  const digits = raw.replace(/\D/g, '').slice(0, MAX_COP_DIGITS);
  const normalized = digits.replace(/^0+(?=\d)/, '');
  return normalized;
}

/** Convierte el valor mostrado o numerico a entero limpio; vacio -> null. */
export function parseCop(value: string | number | null | undefined): number | null {
  if (value === null || value === undefined) {
    return null;
  }
  if (typeof value === 'number') {
    if (!Number.isFinite(value) || value < 0) {
      return null;
    }
    const digits = cleanCopDigits(String(Math.trunc(value)));
    return digits ? Number(digits) : null;
  }
  const digits = cleanCopDigits(value);
  return digits ? Number(digits) : null;
}

/** Formatea un entero COP con separadores de miles es-CO, sin simbolo. */
export function formatCopInput(value: string | number | null | undefined): string {
  if (value === null || value === undefined) {
    return '';
  }
  const digits =
    typeof value === 'number'
      ? cleanCopDigits(Number.isFinite(value) && value >= 0 ? String(Math.trunc(value)) : '')
      : cleanCopDigits(value);
  if (!digits) {
    return '';
  }
  return copGroupFormatter.format(Number(digits));
}

/** Devuelve la posicion del caret tras `digitCount` digitos dentro del texto formateado. */
export function caretPositionForDigits(formatted: string, digitCount: number): number {
  if (digitCount <= 0) {
    return 0;
  }
  let seen = 0;
  for (let index = 0; index < formatted.length; index += 1) {
    if (/\d/.test(formatted[index])) {
      seen += 1;
      if (seen === digitCount) {
        return index + 1;
      }
    }
  }
  return formatted.length;
}
