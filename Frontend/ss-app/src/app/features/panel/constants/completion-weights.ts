import { Profile } from '../models/profile.model';

export interface CompletionSection {
  key: string;
  label: string;
  weight: number;
  complete: boolean;
  hint: string;
}

export interface CompletionResult {
  percent: number;
  sections: CompletionSection[];
  nextStep: CompletionSection | null;
}

/**
 * Completitud de los datos de la persona (Mi perfil). La barra publica del
 * anuncio se calcula en `ad-completion.ts`.
 */
export function computeCompletion(profile: Profile | null): CompletionResult {
  if (!profile) {
    return { percent: 0, sections: [], nextStep: null };
  }

  const age = profile.age ?? 0;
  const sections: CompletionSection[] = [
    {
      key: 'identity',
      label: 'Identidad',
      weight: 30,
      complete:
        !!profile.profileName &&
        !!profile.gender &&
        age >= 18 &&
        !!profile.country,
      hint: 'Completa tu nombre, género, fecha de nacimiento y país.',
    },
    {
      key: 'physical',
      label: 'Datos físicos',
      weight: 20,
      complete:
        profile.heightCm > 0 &&
        profile.weightKg > 0 &&
        !!profile.orientation &&
        !!profile.hairColor,
      hint: 'Agrega estatura, peso, orientación y color de pelo.',
    },
    {
      key: 'contact',
      label: 'Contacto',
      weight: 25,
      complete: !!profile.phoneNumber && profile.channelIds.length >= 1,
      hint: 'Agrega un teléfono y al menos un canal de contacto.',
    },
    {
      key: 'photos',
      label: 'Fotos',
      weight: 25,
      complete: profile.photos.some((photo) => photo.moderationStatus === 'APPROVED'),
      hint: 'Sube al menos una foto aprobada.',
    },
  ];

  const percent = sections.reduce(
    (total, section) => (section.complete ? total + section.weight : total),
    0,
  );

  return {
    percent,
    sections,
    nextStep: sections.find((section) => !section.complete) ?? null,
  };
}
