import {
  clearLocalDraft,
  clearLocalDraftsForAccount,
  loadLocalDraft,
  localDraftKey,
  saveLocalDraft,
} from './ad-draft-storage';

describe('ad-draft-storage', () => {
  beforeEach(() => {
    localStorage.clear();
  });

  afterEach(() => {
    localStorage.clear();
  });

  it('construye la clave con cuenta, perfil y anuncio', () => {
    expect(localDraftKey(10, 2, 5)).toBe('ss.adDraft.10.2.5');
    expect(localDraftKey(10, 2, 'new')).toBe('ss.adDraft.10.2.new');
  });

  it('aísla los borradores por cuenta, perfil y anuncio', () => {
    saveLocalDraft(10, 2, 5, { title: 'Mío' });
    saveLocalDraft(11, 2, 5, { title: 'De otra cuenta' });
    saveLocalDraft(10, 3, 5, { title: 'De otro perfil' });
    saveLocalDraft(10, 2, 6, { title: 'De otro anuncio' });

    expect(loadLocalDraft(10, 2, 5)?.payload).toEqual({ title: 'Mío' });
    expect(loadLocalDraft(11, 2, 5)?.payload).toEqual({ title: 'De otra cuenta' });
    expect(loadLocalDraft(10, 3, 5)?.payload).toEqual({ title: 'De otro perfil' });
    expect(loadLocalDraft(10, 2, 6)?.payload).toEqual({ title: 'De otro anuncio' });
    expect(loadLocalDraft(12, 2, 5)).toBeNull();
  });

  it('solo guarda el payload de texto del formulario', () => {
    saveLocalDraft(10, 2, 5, { title: 'Aviso', summary: 'Resumen' });

    expect(localStorage.length).toBe(1);
    const stored = JSON.parse(localStorage.getItem('ss.adDraft.10.2.5') ?? '{}');
    expect(Object.keys(stored).sort()).toEqual(['payload', 'savedAt']);
    expect(stored.payload).toEqual({ title: 'Aviso', summary: 'Resumen' });
  });

  it('limpia solo el borrador indicado', () => {
    saveLocalDraft(10, 2, 5, { title: 'Uno' });
    saveLocalDraft(10, 2, 6, { title: 'Dos' });

    clearLocalDraft(10, 2, 5);

    expect(loadLocalDraft(10, 2, 5)).toBeNull();
    expect(loadLocalDraft(10, 2, 6)?.payload).toEqual({ title: 'Dos' });
  });

  it('limpia todos los borradores de una cuenta sin tocar los de otras', () => {
    localStorage.setItem('ss.adDraft.10.2.5', '{}');
    localStorage.setItem('ss.adDraft.10.3.new', '{}');
    localStorage.setItem('ss.adDraft.11.2.5', '{}');
    localStorage.setItem('ss.favorites', '[]');

    clearLocalDraftsForAccount(10);

    expect(localStorage.getItem('ss.adDraft.10.2.5')).toBeNull();
    expect(localStorage.getItem('ss.adDraft.10.3.new')).toBeNull();
    expect(localStorage.getItem('ss.adDraft.11.2.5')).not.toBeNull();
    expect(localStorage.getItem('ss.favorites')).not.toBeNull();
  });

  it('no confunde cuentas con prefijos parecidos', () => {
    localStorage.setItem('ss.adDraft.10.2.5', '{}');
    localStorage.setItem('ss.adDraft.100.2.5', '{}');

    clearLocalDraftsForAccount('10');

    expect(localStorage.getItem('ss.adDraft.10.2.5')).toBeNull();
    expect(localStorage.getItem('ss.adDraft.100.2.5')).not.toBeNull();
  });
});
