import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { NotificationService } from '@shared/services/notification/notification.service';
import { resolveApiUrl } from '@shared/utils/api-url';
import { Zone, ZoneApiService } from '@shared/services/zones/zone-api.service';
import { CatalogOptionService } from '../../data-access/catalog-option-service';
import {
  AdDto,
  AdPayload,
  AdPhotoCandidate,
  PanelAdApiService,
} from '../../data-access/panel-ad-api.service';
import { ProfileStateService } from '../../data-access/profile-state.service';

const STEP_LABELS = ['Lo esencial', 'Tu anuncio', 'Fotos', 'Revisar y publicar'];

const DESCRIPTION_TEMPLATES = [
  {
    summary: 'Atención personalizada y discreción en un ambiente cómodo.',
    description:
      'Comparto momentos con personas que buscan una experiencia agradable y sin prisas. Escríbeme para coordinar horario, lugar y detalles.',
  },
  {
    summary: 'Acompañamiento para cenas, eventos y planes especiales.',
    description:
      'Te acompaño a cenas, eventos o planes fuera de casa con buena conversación y presencia. Cuéntame qué necesitas y lo organizamos.',
  },
  {
    summary: 'Disponible para visitas y encuentros con cita previa.',
    description:
      'Atiendo con cita previa en mi zona. Revisa mis servicios y modalidades, y escríbeme para confirmar disponibilidad y tarifa.',
  },
];

@Component({
  selector: 'app-panel-ad-editor',
  imports: [MatButtonModule, MatIconModule, RouterLink],
  templateUrl: './ad-editor.html',
  styleUrls: ['../../styles/panel-page.css', '../../styles/panel-material.css', './ad-editor.css'],
})
export class PanelAdEditor implements OnInit {
  private readonly api = inject(PanelAdApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly state = inject(ProfileStateService);
  private readonly zoneApi = inject(ZoneApiService);
  private readonly catalogOptions = inject(CatalogOptionService);
  private readonly notification = inject(NotificationService);

  readonly stepLabels = STEP_LABELS;
  readonly profiles = this.state.profiles;
  readonly isAgency = this.state.isAgency;
  readonly zones = signal<Zone[]>([]);
  readonly services = this.catalogOptions.services;
  readonly modalities = this.catalogOptions.modalities;
  readonly descriptionTemplates = DESCRIPTION_TEMPLATES;

  readonly adId = signal<string | null>(null);
  readonly adStatus = signal('DRAFT');
  readonly step = signal(1);
  readonly saving = signal(false);
  readonly loading = signal(false);
  readonly candidates = signal<AdPhotoCandidate[]>([]);
  readonly stepError = signal<string | null>(null);
  readonly showPreview = signal(false);
  readonly draggedPhotoId = signal<number | null>(null);

  readonly profileId = signal<number | null>(null);
  readonly title = signal('');
  readonly city = signal('');
  readonly zoneSlug = signal('');
  readonly summary = signal('');
  readonly description = signal('');
  readonly priceFrom = signal('');
  readonly availableAllDay = signal(true);
  readonly scheduleFrom = signal('09:00');
  readonly scheduleTo = signal('21:00');
  readonly photoIds = signal<number[]>([]);
  readonly coverPhotoId = signal<number | null>(null);
  readonly serviceIds = signal<number[]>([]);
  readonly modalityIds = signal<number[]>([]);

  // RF-38: atributos de la persona copiados al anuncio y editables aqui.
  readonly hairColor = signal('');
  readonly heightCm = signal<number | null>(null);
  readonly weightKg = signal<number | null>(null);
  readonly orientation = signal('HETEROSEXUAL');
  readonly bustCm = signal<number | null>(null);
  readonly waistCm = signal<number | null>(null);
  readonly hipsCm = signal<number | null>(null);

  readonly isEditing = computed(() => this.adId() !== null);

  readonly primaryServiceId = computed(() => this.serviceIds()[0] ?? null);

  readonly sortedCandidates = computed(() => {
    const order = this.photoIds();
    return [...this.candidates()].sort((a, b) => {
      const ia = order.indexOf(a.id);
      const ib = order.indexOf(b.id);
      if (ia === -1 && ib === -1) return a.sortOrder - b.sortOrder;
      if (ia === -1) return 1;
      if (ib === -1) return -1;
      return ia - ib;
    });
  });

  readonly previewCoverUrl = computed(() => {
    const id = this.coverPhotoId();
    const candidate = this.candidates().find((photo) => photo.id === id);
    return candidate ? resolveApiUrl(candidate.url) : null;
  });

  readonly previewZoneLabel = computed(() => {
    const zone = this.zones().find((item) => item.slug === this.zoneSlug());
    return zone ? zone.name : 'Zona sin elegir';
  });

  readonly previewServices = computed(() => {
    const ids = this.serviceIds();
    return this.services()
      .filter((service) => ids.includes(service.id))
      .map((service) => service.label)
      .slice(0, 3);
  });

  readonly titleSuggestions = computed(() => {
    const words = new Set<string>();
    const zone = this.zones().find((item) => item.slug === this.zoneSlug());
    if (zone) {
      words.add(zone.name);
    }
    for (const service of this.services()) {
      if (this.serviceIds().includes(service.id)) {
        words.add(service.label);
      }
    }
    const current = this.title().toLowerCase();
    return [...words].filter((word) => word && !current.includes(word.toLowerCase())).slice(0, 6);
  });

  readonly publishChecklist = computed(() => {
    const titleOk = !!this.title().trim();
    const zoneOk = !!this.zoneSlug().trim() && !!this.city().trim();
    const photosOk = this.photoIds().length > 0 && this.coverPhotoId() !== null;
    const textsOk = !!this.summary().trim() && !!this.description().trim();
    const priceOk = !!this.priceFrom().trim();
    const catalogsOk = this.serviceIds().length > 0 && this.modalityIds().length > 0;
    return [
      { label: 'Título público', done: titleOk },
      { label: 'Zona y ciudad', done: zoneOk },
      { label: 'Foto de portada aprobada', done: photosOk },
      { label: 'Descripción corta y larga', done: textsOk },
      { label: 'Tarifa desde', done: priceOk },
      { label: 'Servicios y modalidades', done: catalogsOk },
    ];
  });

  constructor() {
    effect(() => {
      const profiles = this.profiles();
      if (!this.adId() && this.profileId() === null && profiles.length > 0) {
        const profile = profiles[0];
        this.profileId.set(Number(profile.id));
        if (!this.title()) {
          this.title.set((profile.profileName || '').trim().slice(0, 70));
        }
        if (!this.hairColor()) {
          this.hairColor.set(profile.hairColor || '');
        }
        if (this.heightCm() === null) {
          this.heightCm.set(profile.heightCm || null);
        }
        if (this.weightKg() === null) {
          this.weightKg.set(profile.weightKg || null);
        }
        this.orientation.set(profile.orientation || 'HETEROSEXUAL');
        if (this.bustCm() === null) {
          this.bustCm.set(profile.bustCm);
        }
        if (this.waistCm() === null) {
          this.waistCm.set(profile.waistCm);
        }
        if (this.hipsCm() === null) {
          this.hipsCm.set(profile.hipsCm);
        }
      }
    });
  }

  ngOnInit(): void {
    this.catalogOptions.load();
    this.zoneApi.getZones().subscribe({
      next: (zones) => this.zones.set(zones),
      error: () => this.zones.set([]),
    });
    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.adId.set(id);
      this.loadAd(id);
    } else {
      this.loadPreviousAdDefaults();
    }
  }

  private loadPreviousAdDefaults(): void {
    this.api.list().subscribe({
      next: (list) => {
        const previous = list.ads[0]?.ad;
        if (!previous) return;
        if (!this.zoneSlug()) this.zoneSlug.set(previous.zoneSlug ?? '');
        if (!this.city()) this.city.set(previous.city ?? '');
        if (!this.priceFrom() && previous.priceFrom != null) {
          this.priceFrom.set(String(previous.priceFrom));
        }
        this.availableAllDay.set(previous.availableAllDay);
        if (previous.scheduleFrom) this.scheduleFrom.set(previous.scheduleFrom.slice(0, 5));
        if (previous.scheduleTo) this.scheduleTo.set(previous.scheduleTo.slice(0, 5));
        if (this.serviceIds().length === 0) this.serviceIds.set(previous.serviceIds ?? []);
        if (this.modalityIds().length === 0) this.modalityIds.set(previous.modalityIds ?? []);
      },
      error: () => undefined,
    });
  }

  setTitle(event: Event): void {
    this.title.set((event.target as HTMLInputElement).value);
  }

  addSuggestion(word: string): void {
    const current = this.title().trim();
    const next = current ? `${current} ${word}` : word;
    this.title.set(next.slice(0, 70));
  }

  setProfile(value: string): void {
    this.profileId.set(Number(value));
  }

  selectZone(value: string): void {
    this.zoneSlug.set(value);
    const zone = this.zones().find((item) => item.slug === value);
    if (zone) {
      this.city.set(zone.city);
    }
  }

  setPrimaryService(value: string): void {
    const id = value ? Number(value) : null;
    const rest = this.serviceIds().filter((item) => item !== id);
    this.serviceIds.set(id ? [id, ...rest] : rest);
  }

  toggleService(id: number, checked: boolean): void {
    this.serviceIds.update((ids) => (checked ? [...new Set([...ids, id])] : ids.filter((item) => item !== id)));
  }

  toggleModality(id: number, checked: boolean): void {
    this.modalityIds.update((ids) => (checked ? [...new Set([...ids, id])] : ids.filter((item) => item !== id)));
  }

  applyTemplate(index: number): void {
    const template = DESCRIPTION_TEMPLATES[index];
    if (!template) return;
    this.summary.set(template.summary);
    this.description.set(template.description);
  }

  setHeightCm(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.heightCm.set(value === '' ? null : Number(value));
  }

  setWeightKg(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.weightKg.set(value === '' ? null : Number(value));
  }

  setBustCm(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.bustCm.set(value === '' ? null : Number(value));
  }

  setWaistCm(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.waistCm.set(value === '' ? null : Number(value));
  }

  setHipsCm(event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.hipsCm.set(value === '' ? null : Number(value));
  }

  togglePhoto(photo: AdPhotoCandidate, checked: boolean): void {
    if (photo.moderationStatus !== 'APPROVED') {
      return;
    }
    this.photoIds.update((ids) => {
      const next = checked ? [...new Set([...ids, photo.id])] : ids.filter((id) => id !== photo.id);
      if (!checked && this.coverPhotoId() === photo.id) {
        this.coverPhotoId.set(next.length > 0 ? next[0] : null);
      }
      if (checked && this.coverPhotoId() === null) {
        this.coverPhotoId.set(photo.id);
      }
      return next;
    });
  }

  setCover(photoId: number): void {
    if (!this.photoIds().includes(photoId)) {
      this.photoIds.update((ids) => [...ids, photoId]);
    }
    this.coverPhotoId.set(photoId);
  }

  onDragStart(photo: AdPhotoCandidate): void {
    if (this.photoIds().includes(photo.id)) {
      this.draggedPhotoId.set(photo.id);
    }
  }

  onDropPhoto(target: AdPhotoCandidate): void {
    const dragged = this.draggedPhotoId();
    if (dragged === null || dragged === target.id) return;
    if (!this.photoIds().includes(dragged) || !this.photoIds().includes(target.id)) {
      this.draggedPhotoId.set(null);
      return;
    }
    this.photoIds.update((ids) => {
      const next = ids.filter((id) => id !== dragged);
      const index = next.indexOf(target.id);
      next.splice(index, 0, dragged);
      return next;
    });
    this.draggedPhotoId.set(null);
  }

  movePhoto(id: number, direction: -1 | 1): void {
    this.photoIds.update((ids) => {
      const index = ids.indexOf(id);
      const target = index + direction;
      if (index < 0 || target < 0 || target >= ids.length) return ids;
      const next = [...ids];
      [next[index], next[target]] = [next[target], next[index]];
      return next;
    });
  }

  private validateStep(step: number): string | null {
    if (step === 1) {
      const title = this.title().trim();
      if (!title) return 'Escribe un título para tu anuncio.';
      if (title.length > 70) return 'El título no puede superar 70 caracteres.';
      if (!this.zoneSlug().trim()) return 'Selecciona una zona para tu anuncio.';
    }
    if (step === 2 && this.priceFrom().trim()) {
      const price = Number(this.priceFrom());
      if (Number.isNaN(price) || price < 0) return 'La tarifa debe ser un número válido.';
    }
    if (step === 3) {
      if (this.photoIds().length === 0) return 'Selecciona al menos una foto aprobada.';
      if (this.coverPhotoId() === null) return 'Elige una foto de portada.';
    }
    return null;
  }

  async next(): Promise<void> {
    const error = this.validateStep(this.step());
    if (error) {
      this.stepError.set(error);
      this.notification.error(error);
      return;
    }
    if (!(await this.saveDraft(true))) {
      return;
    }
    this.stepError.set(null);
    if (this.step() < this.stepLabels.length) {
      this.step.update((value) => value + 1);
    }
  }

  prev(): void {
    this.stepError.set(null);
    if (this.step() > 1) {
      this.step.update((value) => value - 1);
    }
  }

  async saveDraft(showMessage: boolean): Promise<boolean> {
    if (this.saving()) {
      return false;
    }
    const title = this.title().trim();
    if (!title) {
      this.stepError.set('El título del anuncio es obligatorio.');
      this.notification.error('El título del anuncio es obligatorio.');
      this.step.set(1);
      return false;
    }
    if (title.length > 70) {
      this.stepError.set('El título no puede superar 70 caracteres.');
      this.notification.error('El título no puede superar 70 caracteres.');
      this.step.set(1);
      return false;
    }
    const priceText = this.priceFrom().trim();
    const price = priceText ? Number(priceText) : null;
    if (priceText && (price === null || Number.isNaN(price) || price < 0)) {
      this.stepError.set('La tarifa debe ser un número válido.');
      this.notification.error('La tarifa debe ser un número válido.');
      this.step.set(2);
      return false;
    }
    const payload: AdPayload = {
      profileId: this.profileId(),
      title,
      city: this.city().trim() || undefined,
      zoneSlug: this.zoneSlug().trim(),
      summary: this.summary().trim(),
      description: this.description().trim(),
      priceFrom: price,
      currency: 'COP',
      availableAllDay: this.availableAllDay(),
      scheduleFrom: this.scheduleFrom() || null,
      scheduleTo: this.scheduleTo() || null,
      photoIds: this.photoIds(),
      coverPhotoId: this.coverPhotoId(),
      serviceIds: this.serviceIds(),
      modalityIds: this.modalityIds(),
      hairColor: this.hairColor(),
      heightCm: this.heightCm(),
      weightKg: this.weightKg(),
      orientation: this.orientation(),
      bustCm: this.bustCm(),
      waistCm: this.waistCm(),
      hipsCm: this.hipsCm(),
    };

    this.saving.set(true);
    try {
      let ad: AdDto;
      const id = this.adId();
      if (id) {
        ad = await firstValueFrom(this.api.update(id, payload));
      } else {
        ad = await firstValueFrom(this.api.create(payload));
        this.adId.set(String(ad.id));
      }
      this.adStatus.set(ad.status);
      this.photoIds.set(ad.photoIds ?? []);
      this.coverPhotoId.set(ad.coverPhotoId ?? null);
      this.serviceIds.set(ad.serviceIds ?? []);
      this.modalityIds.set(ad.modalityIds ?? []);
      if (!id) {
        this.loadCandidates(String(ad.id));
      }
      if (showMessage) {
        this.notification.success('Borrador guardado.');
      }
      return true;
    } catch (error) {
      this.notification.error(this.errorMessage(error, 'No se pudo guardar el anuncio.'));
      return false;
    } finally {
      this.saving.set(false);
    }
  }

  async openPreview(): Promise<void> {
    if (!(await this.saveDraft(false))) {
      return;
    }
    const id = this.adId();
    if (id && typeof window !== 'undefined') {
      window.open(`/preview/ads/${id}`, '_blank', 'noopener');
    }
  }

  async goToProfile(): Promise<void> {
    const profileId = this.profileId();
    if (!profileId) return;
    await this.saveDraft(false);
    const adId = this.adId();
    void this.router.navigate(['/panel', 'profiles', String(profileId)], {
      queryParams: adId ? { returnTo: `/panel/anuncios/${adId}/edit` } : {},
    });
  }

  refreshFromProfile(): void {
    const id = this.adId();
    if (!id) {
      this.notification.error('Guarda el borrador antes de actualizar desde tu perfil.');
      return;
    }
    this.api.refreshFromProfile(id).subscribe({
      next: (ad) => {
        this.applyAd(ad);
        this.notification.success('Datos físicos actualizados desde tu perfil.');
      },
      error: () => this.notification.error('No se pudieron actualizar los datos del perfil.'),
    });
  }

  async publish(): Promise<void> {
    for (let step = 1; step <= 3; step += 1) {
      const error = this.validateStep(step);
      if (error) {
        this.step.set(step);
        this.stepError.set(error);
        this.notification.error(error);
        return;
      }
    }
    if (!(await this.saveDraft(false))) {
      return;
    }
    const id = this.adId();
    if (!id) {
      return;
    }
    this.saving.set(true);
    try {
      const ad = await firstValueFrom(this.api.publish(id));
      this.adStatus.set(ad.status);
      this.notification.success(
        ad.status === 'ACTIVE' ? 'Anuncio publicado.' : 'Anuncio enviado a revisión.',
      );
      void this.router.navigate(['/panel/anuncios']);
    } catch (error) {
      const message = this.errorMessage(error, 'No se pudo publicar el anuncio.');
      if (message.toLowerCase().includes('verifica tu edad') || message.toLowerCase().includes('verify your age')) {
        this.notification.error(message);
        void this.router.navigate(['/panel/verification']);
      } else {
        this.notification.error(message);
      }
    } finally {
      this.saving.set(false);
    }
  }

  private loadAd(id: string): void {
    this.loading.set(true);
    this.api.get(id).subscribe({
      next: (ad) => {
        this.loading.set(false);
        this.applyAd(ad);
        this.loadCandidates(id);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.notification.error(this.errorMessage(error, 'No se pudo cargar el anuncio.'));
      },
    });
  }

  private applyAd(ad: AdDto): void {
    this.adStatus.set(ad.status);
    this.profileId.set(ad.profileId);
    this.title.set(ad.title);
    this.city.set(ad.city ?? '');
    this.zoneSlug.set(ad.zoneSlug ?? '');
    this.summary.set(ad.summary ?? '');
    this.description.set(ad.description ?? '');
    this.priceFrom.set(ad.priceFrom != null ? String(ad.priceFrom) : '');
    this.availableAllDay.set(ad.availableAllDay);
    this.scheduleFrom.set(ad.scheduleFrom ? ad.scheduleFrom.slice(0, 5) : '09:00');
    this.scheduleTo.set(ad.scheduleTo ? ad.scheduleTo.slice(0, 5) : '21:00');
    this.photoIds.set(ad.photoIds ?? []);
    this.coverPhotoId.set(ad.coverPhotoId ?? null);
    this.serviceIds.set(ad.serviceIds ?? []);
    this.modalityIds.set(ad.modalityIds ?? []);
    this.hairColor.set(ad.hairColor ?? '');
    this.heightCm.set(ad.heightCm ?? null);
    this.weightKg.set(ad.weightKg ?? null);
    this.orientation.set(ad.orientation ?? 'HETEROSEXUAL');
    this.bustCm.set(ad.bustCm ?? null);
    this.waistCm.set(ad.waistCm ?? null);
    this.hipsCm.set(ad.hipsCm ?? null);
  }

  private loadCandidates(id: string): void {
    this.api.photoCandidates(id).subscribe({
      next: (candidates) => this.candidates.set(candidates),
      error: () => this.candidates.set([]),
    });
  }

  private errorMessage(error: unknown, fallback: string): string {
    if (error instanceof HttpErrorResponse) {
      const body = error.error;
      if (typeof body === 'string' && body.trim()) {
        return body;
      }
      if (body && typeof body === 'object' && 'error' in body) {
        return String((body as { error: unknown }).error);
      }
    }
    return fallback;
  }
}
