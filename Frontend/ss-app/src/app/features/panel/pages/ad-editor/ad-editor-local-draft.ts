import { AdPayload } from '../../data-access/panel-ad-api.service';

export interface LocalAdDraft {
  savedAt: string;
  payload: Partial<AdPayload>;
}

const PREFIX = 'ss.adDraft.';

function key(adId: string): string {
  return `${PREFIX}${adId}`;
}

export function saveLocalDraft(adId: string, payload: Partial<AdPayload>): void {
  if (typeof localStorage === 'undefined') {
    return;
  }
  try {
    localStorage.setItem(
      key(adId),
      JSON.stringify({ savedAt: new Date().toISOString(), payload } satisfies LocalAdDraft),
    );
  } catch {
    // Sin almacenamiento disponible: el editor sigue funcionando en memoria.
  }
}

export function loadLocalDraft(adId: string): LocalAdDraft | null {
  if (typeof localStorage === 'undefined') {
    return null;
  }
  try {
    const raw = localStorage.getItem(key(adId));
    if (!raw) {
      return null;
    }
    const parsed = JSON.parse(raw) as Partial<LocalAdDraft>;
    if (!parsed || typeof parsed !== 'object' || !parsed.payload || typeof parsed.payload !== 'object') {
      return null;
    }
    return {
      savedAt: typeof parsed.savedAt === 'string' ? parsed.savedAt : new Date().toISOString(),
      payload: parsed.payload,
    };
  } catch {
    return null;
  }
}

export function clearLocalDraft(adId: string): void {
  if (typeof localStorage === 'undefined') {
    return;
  }
  try {
    localStorage.removeItem(key(adId));
  } catch {
    // Ignorar errores de almacenamiento.
  }
}
