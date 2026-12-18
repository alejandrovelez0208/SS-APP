export type ProfileType = 'independent' | 'agency' | 'member';

export type CredentialsFieldKey = 'user-name' | 'email-and-password';

export interface CredentialsField {
  key: CredentialsFieldKey;
}

export const CREDENTIALS_FIELDS: CredentialsField[] = [
  {
    key: 'user-name',
  },
  {
    key: 'email-and-password',
  },
];
