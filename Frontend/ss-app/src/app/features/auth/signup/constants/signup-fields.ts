export type ProfileType = 'independent' | 'agency' | 'member';

export interface ProfileTypeOption {
  value: ProfileType;
  title: string;
  description: string;
  img: string;
  class: string;
}

/**
 * Member queda implementado pero oculto hasta que exista una propuesta de
 * valor real (favoritos, contacto, panel de miembro). Cambiar a true lo
 * reactiva sin tocar el resto del flujo.
 */
export const MEMBER_SIGNUP_ENABLED = false;

export const PROFILE_TYPE_OPTIONS: ProfileTypeOption[] = [
  {
    value: 'independent',
    title: 'Independent',
    description: 'I want to publish my own profile.',
    img: '/woman.png',
    class: 'type-escort',
  },
  {
    value: 'agency',
    title: 'Studio',
    description: 'I manage several profiles.',
    img: '/woman.png',
    class: 'type-member',
  },
  {
    value: 'member',
    title: 'Member',
    description: 'I am a member looking for escorts.',
    img: '/man.png',
    class: 'type-member',
  },
];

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
