export type PreferenceValue = 'MAN' | 'WOMAN' | 'EVERYONE';

export interface PreferenceOption {
  value: PreferenceValue;
  label: string;
}

export const PREFERENCE_OPTIONS: readonly PreferenceOption[] = [
  { value: 'MAN', label: 'Man' },
  { value: 'WOMAN', label: 'Woman' },
  { value: 'EVERYONE', label: 'Everyone' },
];
