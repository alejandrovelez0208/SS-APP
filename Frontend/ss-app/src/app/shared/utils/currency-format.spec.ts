import { describe, expect, it } from 'vitest';
import {
  caretPositionForDigits,
  cleanCopDigits,
  formatCopInput,
  parseCop,
} from './currency-format';

describe('currency-format COP', () => {
  it('cleans digits removing non digits, leading zeros and limiting length', () => {
    expect(cleanCopDigits('90.000')).toBe('90000');
    expect(cleanCopDigits('$ 2.500.000')).toBe('2500000');
    expect(cleanCopDigits('000123')).toBe('123');
    expect(cleanCopDigits('000')).toBe('0');
    expect(cleanCopDigits('12345678901234')).toBe('1234567890');
    expect(cleanCopDigits('abc')).toBe('');
  });

  it('parses displayed or numeric values to clean integers', () => {
    expect(parseCop('90.000')).toBe(90000);
    expect(parseCop('$ 2.500.000')).toBe(2500000);
    expect(parseCop('0')).toBe(0);
    expect(parseCop('')).toBeNull();
    expect(parseCop('abc')).toBeNull();
    expect(parseCop(null)).toBeNull();
    expect(parseCop(undefined)).toBeNull();
    expect(parseCop(250000)).toBe(250000);
    expect(parseCop(-10)).toBeNull();
  });

  it('formats integers with es-CO thousands separators', () => {
    expect(formatCopInput('250000')).toBe('250.000');
    expect(formatCopInput('2500000')).toBe('2.500.000');
    expect(formatCopInput(90000)).toBe('90.000');
    expect(formatCopInput('0')).toBe('0');
    expect(formatCopInput(0)).toBe('0');
    expect(formatCopInput('')).toBe('');
    expect(formatCopInput(null)).toBe('');
    expect(formatCopInput(-5)).toBe('');
  });

  it('computes caret position after a number of digits', () => {
    expect(caretPositionForDigits('2.500.000', 0)).toBe(0);
    expect(caretPositionForDigits('2.500.000', 1)).toBe(1);
    expect(caretPositionForDigits('2.500.000', 2)).toBe(3);
    expect(caretPositionForDigits('2.500.000', 7)).toBe(9);
  });
});
