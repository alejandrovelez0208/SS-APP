import { AdDto } from '../data-access/panel-ad-api.service';
import { CompletionResult, CompletionSection } from './completion-weights';

interface AdSectionDefinition {
  key: string;
  label: string;
  weight: number;
  hint: string;
  complete: (ad: AdDto) => boolean;
}

const AD_SECTIONS: AdSectionDefinition[] = [
  {
    key: 'title',
    label: 'Título',
    weight: 15,
    hint: 'Escribe un título público para tu anuncio.',
    complete: (ad) => !!ad.title && !!ad.title.trim(),
  },
  {
    key: 'zone',
    label: 'Zona',
    weight: 15,
    hint: 'Selecciona la zona donde quieres aparecer en el directorio.',
    complete: (ad) => !!ad.zoneSlug && !!ad.city,
  },
  {
    key: 'summary',
    label: 'Descripción corta',
    weight: 10,
    hint: 'Agrega una descripción corta que resuma tu anuncio.',
    complete: (ad) => !!ad.summary && !!ad.summary.trim(),
  },
  {
    key: 'description',
    label: 'Descripción larga',
    weight: 10,
    hint: 'Cuenta más detalles en la descripción larga.',
    complete: (ad) => !!ad.description && !!ad.description.trim(),
  },
  {
    key: 'photos',
    label: 'Foto de portada',
    weight: 25,
    hint: 'Sube fotos aprobadas y elige una portada para tu anuncio.',
    complete: (ad) =>
      (ad.photoIds?.length ?? 0) > 0 && ad.coverPhotoId != null,
  },
  {
    key: 'price',
    label: 'Tarifa',
    weight: 10,
    hint: 'Indica una tarifa desde para mostrar el precio en el listado.',
    complete: (ad) => ad.priceFrom != null && ad.priceFrom > 0,
  },
  {
    key: 'services',
    label: 'Servicios',
    weight: 5,
    hint: 'Selecciona al menos un servicio.',
    complete: (ad) => (ad.serviceIds?.length ?? 0) > 0,
  },
  {
    key: 'modalities',
    label: 'Modalidades',
    weight: 5,
    hint: 'Selecciona al menos una modalidad.',
    complete: (ad) => (ad.modalityIds?.length ?? 0) > 0,
  },
  {
    key: 'schedule',
    label: 'Horario',
    weight: 5,
    hint: 'Define tu disponibilidad u horario.',
    complete: (ad) =>
      ad.availableAllDay || (!!ad.scheduleFrom && !!ad.scheduleTo),
  },
];

/**
 * Completitud del anuncio: mismos pesos y reglas que el backend
 * (`AdCompleteness`) para que la barra del panel y la visibilidad publica
 * cuenten la misma historia.
 */
export function computeAdCompletion(ad: AdDto | null): CompletionResult {
  const sections: CompletionSection[] = AD_SECTIONS.map((definition) => ({
    key: definition.key,
    label: definition.label,
    weight: definition.weight,
    complete: ad ? definition.complete(ad) : false,
    hint: definition.hint,
  }));

  const percent = ad
    ? sections.reduce(
        (total, section) => (section.complete ? total + section.weight : total),
        0,
      )
    : 0;

  return {
    percent,
    sections,
    nextStep: sections.find((section) => !section.complete) ?? null,
  };
}
