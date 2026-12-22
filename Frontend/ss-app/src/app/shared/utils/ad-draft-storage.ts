export interface LocalAdDraft<TPayload extends object = Record<string, unknown>> {
  savedAt: string;
  payload: TPayload;
}

const PREFIX = 'ss.adDraft.';

export function localDraftKey(
  accountId: string | number,
  profileId: string | number,
  adId: string | number,
): string {
  return `${PREFIX}${accountId}.${profileId}.${adId}`;
}

export function saveLocalDraft<TPayload extends object>(
  accountId: string | number,
  profileId: string | number,
  adId: string | number,
  payload: TPayload,
): void {
  if (typeof localStorage === 'undefined') {
    return;
  }
  try {
    localStorage.setItem(
      localDraftKey(accountId, profileId, adId),
      JSON.stringify({ savedAt: new Date().toISOString(), payload }),
    );
  } catch {
    // Sin almacenamiento disponible: el editor sigue funcionando en memoria.
  }
}

export function loadLocalDraft<TPayload extends object = Record<string, unknown>>(
  accountId: string | number,
  profileId: string | number,
  adId: string | number,
): LocalAdDraft<TPayload> | null {
  if (typeof localStorage === 'undefined') {
    return null;
  }
  try {
    const raw = localStorage.getItem(localDraftKey(accountId, profileId, adId));
    if (!raw) {
      return null;
    }
    const parsed = JSON.parse(raw) as Partial<LocalAdDraft<TPayload>>;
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

export function clearLocalDraft(
  accountId: string | number,
  profileId: string | number,
  adId: string | number,
): void {
  if (typeof localStorage === 'undefined') {
    return;
  }
  try {
    localStorage.removeItem(localDraftKey(accountId, profileId, adId));
  } catch {
    // Ignorar errores de almacenamiento.
  }
}

/** HU-05: elimina todos los borradores locales de una cuenta al cerrar sesión. */
export function clearLocalDraftsForAccount(accountId: string | number | null | undefined): void {
  if (typeof localStorage === 'undefined' || accountId === null || accountId === undefined) {
    return;
  }
  const prefix = `${PREFIX}${accountId}.`;
  try {
    const keys: string[] = [];
    for (let index = 0; index < localStorage.length; index += 1) {
      const key = localStorage.key(index);
      if (key?.startsWith(prefix)) {
        keys.push(key);
      }
    }
    keys.forEach((key) => localStorage.removeItem(key));
  } catch {
    // Ignorar errores de almacenamiento.
  }
}
