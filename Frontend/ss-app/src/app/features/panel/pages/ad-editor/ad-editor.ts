import { CurrencyPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Observable, firstValueFrom } from 'rxjs';
import { DialogService } from '@shared/services/dialog/dialog.service';
import { SiteConfigService } from '@core/config/site-config.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { resolveApiUrl } from '@shared/utils/api-url';
import { CurrencyInputDirective } from '@shared/directives/currency-input.directive';
import { parseCop } from '@shared/utils/currency-format';
import { Zone, ZoneApiService } from '@shared/services/zones/zone-api.service';
import { CatalogOptionService } from '../../data-access/catalog-option-service';
import {
  AdDto,
  AdPayload,
  AdPhotoCandidate,
  PanelAdApiService,
} from '../../data-access/panel-ad-api.service';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { ProfileStateService } from '../../data-access/profile-state.service';
import {
  clearLocalDraft,
  loadLocalDraft,
  saveLocalDraft,
} from '@shared/utils/ad-draft-storage';

const STEP_LABELS = ['Lo esencial', 'Tu anuncio', 'Fotos', 'Revisar y publicar'];

const SECTION_STEPS: Record<string, number> = {
  title: 1,
  zone: 1,
  summary: 2,
  description: 2,
  price: 2,
  services: 2,
  modalities: 2,
  schedule: 2,
  photos: 3,
};

export interface DescriptionTemplate {
  id: string;
  title: string;
  summary: string;
  description: string;
}

@Component({
  selector: 'app-panel-ad-editor',
  imports: [CurrencyInputDirective, CurrencyPipe, MatButtonModule, MatIconModule, RouterLink],
  templateUrl: './ad-editor.html',
  styleUrls: ['../../styles/panel-page.css', '../../styles/panel-material.css', './ad-editor.css'],
})
export class PanelAdEditor implements OnInit {
  private readonly api = inject(PanelAdApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly state = inject(ProfileStateService);
  private readonly auth = inject(AuthSessionService);
  private readonly zoneApi = inject(ZoneApiService);
  private readonly catalogOptions = inject(CatalogOptionService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(DialogService);
  private readonly siteConfig = inject(SiteConfigService);

  readonly stepLabels = STEP_LABELS;
  readonly profiles = this.state.profiles;
  readonly isAgency = this.state.isAgency;
  readonly zones = signal<Zone[]>([]);
  readonly zonesLoaded = signal(false);
  readonly services = this.catalogOptions.services;
  readonly modalities = this.catalogOptions.modalities;
  readonly descriptionTemplates = signal<DescriptionTemplate[]>([]);
  readonly titlePlaceholder = computed(() => this.siteConfig.value('ad_editor_placeholder', ''));

  readonly adId = signal<string | null>(null);
  readonly adStatus = signal('DRAFT');
  readonly step = signal(1);
  readonly saving = signal(false);
  readonly saveState = signal<'idle' | 'saving' | 'saved' | 'error'>('idle');
  readonly limitReached = signal(false);
  readonly upgradeQueryParams = computed(() => ({
    audience: this.isAgency() ? 'AGENCY' : 'INDEPENDENT',
  }));
  readonly lastSavedAt = signal<Date | null>(null);
  readonly loading = signal(false);
  readonly candidates = signal<AdPhotoCandidate[]>([]);
  readonly stepError = signal<string | null>(null);
  readonly showPreview = signal(false);
  readonly draggedPhotoId = signal<number | null>(null);
  private readonly pendingFocus = signal<string | null>(null);
  readonly selectedTemplateId = signal<string | null>(null);
  readonly templateFeedback = signal<string | null>(null);
  readonly undoSnapshot = signal<{ summary: string; description: string } | null>(null);

  readonly profileId = signal<number | null>(null);
  readonly title = signal('');
  readonly city = signal('');
  readonly zoneSlug = signal('');
  readonly inactiveZone = computed(
    () =>
      this.zonesLoaded() &&
      !!this.zoneSlug().trim() &&
      !this.zones().some((zone) => zone.slug === this.zoneSlug()),
  );
  readonly inactiveZoneLabel = computed(() =>
    this.zoneSlug()
      .split('-')
      .filter(Boolean)
      .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
      .join(' '),
  );
  readonly zoneAvailable = computed(
    () =>
      !!this.zoneSlug().trim() &&
      (!this.zonesLoaded() || this.zones().some((zone) => zone.slug === this.zoneSlug())),
  );
  readonly summary = signal('');
  readonly description = signal('');
  readonly priceFrom = signal('');
  readonly priceFromNumber = computed(() => parseCop(this.priceFrom()));
  readonly currency = computed(() => this.siteConfig.value('default_currency', 'COP') || 'COP');
  readonly availableAllDay = signal(true);
  readonly scheduleFrom = signal(this.siteConfig.value('default_schedule_from', ''));
  readonly scheduleTo = signal(this.siteConfig.value('default_schedule_to', ''));
  readonly photoIds = signal<number[]>([]);
  readonly coverPhotoId = signal<number | null>(null);
  readonly serviceIds = signal<number[]>([]);
  readonly modalityIds = signal<number[]>([]);

  // RF-38: atributos de la persona copiados al anuncio y editables aqui.
  readonly hairColor = signal('');
  readonly heightCm = signal<number | null>(null);
  readonly weightKg = signal<number | null>(null);
  readonly orientation = signal(this.siteConfig.value('default_orientation', ''));
  readonly bustCm = signal<number | null>(null);
  readonly waistCm = signal<number | null>(null);
  readonly hipsCm = signal<number | null>(null);

  readonly isEditing = computed(() => this.adId() !== null);
  readonly isPublished = computed(() => this.adStatus() === 'ACTIVE');

  setPriceFrom(value: number | null): void {
    this.priceFrom.set(value === null ? '' : String(value));
  }

  private readonly lastSavedSnapshot = signal<string | null>(null);

  private readonly formSnapshot = computed(() =>
    JSON.stringify({
      profileId: this.profileId(),
      title: this.title().trim(),
      city: this.city().trim(),
      zoneSlug: this.zoneSlug(),
      summary: this.summary(),
      description: this.description(),
      priceFrom: this.priceFrom(),
      availableAllDay: this.availableAllDay(),
      scheduleFrom: this.scheduleFrom(),
      scheduleTo: this.scheduleTo(),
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
    }),
  );

  readonly dirty = computed(
    () => this.lastSavedSnapshot() !== null && this.formSnapshot() !== this.lastSavedSnapshot(),
  );

  readonly saveStatusText = computed(() => {
    if (this.saving() || this.saveState() === 'saving') {
      return 'Guardando…';
    }
    if (this.saveState() === 'error') {
      return 'No se pudo guardar';
    }
    if (this.dirty() && this.isPublished()) {
      return 'Cambios sin guardar';
    }
    if (this.dirty()) {
      return 'Cambios sin guardar';
    }
    if (this.lastSavedAt()) {
      return 'Guardado';
    }
    return this.isEditing() ? 'Sin cambios' : '';
  });

  readonly primaryServiceId = computed<string>(() => {
    const id = this.serviceIds()[0];
    return id != null ? String(id) : '';
  });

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
    const zoneOk = this.zoneAvailable() && !!this.city().trim();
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
        this.orientation.set(profile.orientation || this.siteConfig.value('default_orientation', ''));
        if (this.bustCm() === null) {
          this.bustCm.set(profile.bustCm);
        }
        if (this.waistCm() === null) {
          this.waistCm.set(profile.waistCm);
        }
        if (this.hipsCm() === null) {
          this.hipsCm.set(profile.hipsCm);
        }
        this.scheduleNewBaseline();
      }
    });

    // Borrador local para no perder cambios al salir/volver (especialmente ACTIVE).
    effect(() => {
      const id = this.adId();
      if (!id || !this.dirty() || this.loading()) {
        return;
      }
      saveLocalDraft(this.draftAccountKey(), this.draftProfileKey(), id, this.buildPayload());
    });

    // Profundiza un enlace desde Resumen en el paso/campo solicitado.
    effect((onCleanup) => {
      const focus = this.pendingFocus();
      if (!focus || this.loading()) {
        return;
      }
      const timer = setTimeout(() => this.applyRequestedFocus(focus), 0);
      onCleanup(() => clearTimeout(timer));
    });

    // Autoguardado del borrador solo para anuncios no publicados; un ACTIVE
    // requiere confirmacion porque pasa a revision y deja de ser visible.
    effect((onCleanup) => {
      const id = this.adId();
      const dirty = this.dirty();
      const status = this.adStatus();
      const title = this.title().trim();
      if (!id || !dirty || status === 'ACTIVE' || this.loading() || this.saving()) {
        return;
      }
      if (!title || title.length > 70) {
        return;
      }
      const timer = setTimeout(() => {
        void this.saveDraft(false);
      }, 1200);
      onCleanup(() => clearTimeout(timer));
    });
  }

  private baselineTimer: ReturnType<typeof setTimeout> | null = null;

  private scheduleNewBaseline(): void {
    if (this.adId()) {
      return;
    }
    if (this.baselineTimer) {
      clearTimeout(this.baselineTimer);
    }
    this.baselineTimer = setTimeout(() => {
      if (!this.adId() && !this.saving()) {
        this.lastSavedSnapshot.set(this.formSnapshot());
      }
    }, 150);
  }

  ngOnInit(): void {
    this.catalogOptions.load();
    this.api.adTemplates().subscribe({
      next: (templates) =>
        this.descriptionTemplates.set(
          templates.map((template) => ({
            id: String(template.id),
            title: template.title,
            summary: template.summary,
            description: template.description,
          })),
        ),
      error: () => this.descriptionTemplates.set([]),
    });
    this.zoneApi.getZones().subscribe({
      next: (zones) => {
        this.zones.set(zones);
        this.zonesLoaded.set(true);
      },
      error: () => {
        this.zones.set([]);
        this.zonesLoaded.set(true);
      },
    });
    const params = this.route.snapshot.queryParamMap;
    const focus = params.get('focus');
    const focusStep = focus ? SECTION_STEPS[focus] : undefined;
    const requestedStep = Number(params.get('step'));
    if (focusStep) {
      this.step.set(focusStep);
    } else if (
      Number.isInteger(requestedStep) &&
      requestedStep >= 1 &&
      requestedStep <= STEP_LABELS.length
    ) {
      this.step.set(requestedStep);
    }
    if (focus) {
      this.pendingFocus.set(focus);
    }

    const id = this.route.snapshot.paramMap.get('id');
    if (id) {
      this.adId.set(id);
      this.loadAd(id);
    } else {
      this.loadPreviousAdDefaults();
    }
  }

  private applyRequestedFocus(key: string): void {
    if (typeof document === 'undefined') {
      return;
    }
    const anchor = document.getElementById(`section-${key}`);
    if (!anchor) {
      this.pendingFocus.set(null);
      return;
    }
    anchor.scrollIntoView({ behavior: 'smooth', block: 'center' });
    const control = anchor.matches('input, select, textarea, button')
      ? anchor
      : anchor.querySelector<HTMLElement>(
          'input:not([disabled]), select:not([disabled]), textarea:not([disabled]), button:not([disabled])',
        );
    control?.focus({ preventScroll: true });
    this.pendingFocus.set(null);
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
        this.scheduleNewBaseline();
      },
      error: () => this.scheduleNewBaseline(),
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

  useTemplate(template: DescriptionTemplate): void {
    const hasText = !!this.summary().trim() || !!this.description().trim();
    if (!hasText) {
      this.applyTemplate(template);
      return;
    }
    this.dialog
      .openConfirmation(
        '¿Reemplazar tu descripción?',
        'Se reemplazarán la descripción corta y larga actuales por este ejemplo.',
        'Reemplazar',
        'Cancelar',
        'warning',
      )
      .subscribe((confirmed) => {
        if (confirmed) {
          this.applyTemplate(template);
        }
      });
  }

  private applyTemplate(template: DescriptionTemplate): void {
    this.undoSnapshot.set({ summary: this.summary(), description: this.description() });
    this.summary.set(template.summary);
    this.description.set(template.description);
    this.selectedTemplateId.set(template.id);
    this.templateFeedback.set('Ejemplo aplicado. Puedes editarlo o deshacerlo.');
    this.stepError.set(null);
  }

  undoTemplate(): void {
    const snapshot = this.undoSnapshot();
    if (!snapshot) {
      return;
    }
    this.summary.set(snapshot.summary);
    this.description.set(snapshot.description);
    this.undoSnapshot.set(null);
    this.selectedTemplateId.set(null);
    this.templateFeedback.set('Se restauró tu descripción anterior.');
  }

  onSummaryInput(event: Event): void {
    this.summary.set((event.target as HTMLTextAreaElement).value);
    this.clearTemplateState();
  }

  onDescriptionInput(event: Event): void {
    this.description.set((event.target as HTMLTextAreaElement).value);
    this.clearTemplateState();
  }

  private clearTemplateState(): void {
    this.selectedTemplateId.set(null);
    this.templateFeedback.set(null);
    this.undoSnapshot.set(null);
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
      if (this.zonesLoaded() && !this.zoneAvailable()) {
        return 'La zona seleccionada ya no está disponible. Elige otra zona.';
      }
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
    // Un anuncio publicado no se guarda en servidor al avanzar: el guardado
    // enviaria el anuncio a revision y lo ocultaria sin confirmacion.
    if (!this.isPublished() && !(await this.saveDraft(true))) {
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

  private buildPayload(): AdPayload {
    const priceText = this.priceFrom().trim();
    return {
      profileId: this.profileId(),
      title: this.title().trim(),
      city: this.city().trim() || undefined,
      zoneSlug: this.zoneSlug().trim(),
      summary: this.summary().trim(),
      description: this.description().trim(),
      priceFrom: priceText ? Number(priceText) : null,
      currency: this.siteConfig.value('default_currency', ''),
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
    if (this.zonesLoaded() && this.zoneSlug().trim() && !this.zoneAvailable()) {
      const message = 'La zona seleccionada ya no está disponible. Elige otra zona.';
      this.stepError.set(message);
      this.notification.error(message);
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
    const payload = this.buildPayload();
    const wasActive = this.adStatus() === 'ACTIVE';

    this.saving.set(true);
    this.saveState.set('saving');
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
      this.lastSavedSnapshot.set(this.formSnapshot());
      clearLocalDraft(this.draftAccountKey(), this.draftProfileKey(), String(ad.id));
      this.saveState.set('saved');
      this.lastSavedAt.set(new Date());
      this.limitReached.set(false);
      void this.state.load();
      if (showMessage) {
        if (wasActive && ad.status === 'PENDING_REVIEW') {
          this.notification.success(
            'Anuncio enviado a revisión. Dejará de ser visible hasta que lo aprobemos.',
          );
        } else if (wasActive && ad.status === 'ACTIVE') {
          this.notification.success('Cambios guardados. Tu anuncio sigue publicado.');
        } else if (ad.status === 'DRAFT') {
          this.notification.success('Borrador guardado.');
        } else {
          this.notification.success('Cambios guardados.');
        }
      }
      return true;
    } catch (error) {
      this.saveState.set('error');
      const message = this.errorMessage(error, 'No se pudo guardar el anuncio.');
      this.limitReached.set(this.isLimitError(message));
      this.notification.error(message);
      return false;
    } finally {
      this.saving.set(false);
    }
  }

  async openPreview(): Promise<void> {
    if (!this.isPublished() && !(await this.saveDraft(false))) {
      return;
    }
    const id = this.adId();
    if (id && typeof window !== 'undefined') {
      window.open(`/preview/listings/${id}`, '_blank', 'noopener');
    }
  }

  async goToProfile(): Promise<void> {
    const profileId = this.profileId();
    if (!profileId) return;
    if (!this.isPublished()) {
      await this.saveDraft(false);
    } else if (this.adId() && this.dirty()) {
      saveLocalDraft(
        this.draftAccountKey(),
        this.draftProfileKey(),
        this.adId()!,
        this.buildPayload(),
      );
    }
    const adId = this.adId();
    this.allowLeaveOnce = true;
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
    const hadOtherChanges = this.dirty();
    this.api.refreshFromProfile(id).subscribe({
      next: (ad) => {
        this.applyAd(ad);
        if (!hadOtherChanges) {
          this.lastSavedSnapshot.set(this.formSnapshot());
        }
        this.notification.success('Datos físicos actualizados desde tu perfil.');
      },
      error: () => this.notification.error('No se pudieron actualizar los datos del perfil.'),
    });
  }

  private hasRequiredSteps(): boolean {
    for (let step = 1; step <= 3; step += 1) {
      const error = this.validateStep(step);
      if (error) {
        this.step.set(step);
        this.stepError.set(error);
        this.notification.error(error);
        return false;
      }
    }
    return true;
  }

  saveActiveChanges(): void {
    if (!this.hasRequiredSteps()) {
      return;
    }
    void this.saveDraft(true);
  }

  confirmLeave(): boolean | Observable<boolean> {
    if (!this.dirty() || this.saving()) {
      return true;
    }
    if (this.allowLeaveOnce) {
      this.allowLeaveOnce = false;
      return true;
    }
    const hasId = !!this.adId();
    return this.dialog.openConfirmation(
      '¿Salir sin guardar?',
      hasId
        ? 'Tienes cambios sin guardar. Se conservarán como borrador local en este dispositivo para que los recuperes al volver.'
        : 'Tienes cambios sin guardar en este anuncio. Si sales ahora se perderán.',
      'Salir sin guardar',
      'Seguir editando',
      'warning',
    );
  }

  private allowLeaveOnce = false;

  async publish(): Promise<void> {
    if (!this.hasRequiredSteps()) {
      return;
    }
    if (!(await this.saveDraft(false))) {
      return;
    }
    const id = this.adId();
    if (!id) {
      return;
    }
    this.saving.set(true);
    this.saveState.set('saving');
    try {
      const ad = await firstValueFrom(this.api.publish(id));
      this.adStatus.set(ad.status);
      this.lastSavedSnapshot.set(this.formSnapshot());
      clearLocalDraft(this.draftAccountKey(), this.draftProfileKey(), id);
      this.saveState.set('saved');
      this.lastSavedAt.set(new Date());
      this.limitReached.set(false);
      void this.state.load();
      this.notification.success(
        ad.status === 'ACTIVE' ? 'Anuncio publicado.' : 'Anuncio enviado a revisión.',
      );
      this.allowLeaveOnce = true;
      void this.router.navigate(['/panel/anuncios']);
    } catch (error) {
      this.saveState.set('error');
      const message = this.errorMessage(error, 'No se pudo publicar el anuncio.');
      this.limitReached.set(this.isLimitError(message));
      if (message.toLowerCase().includes('verifica tu edad') || message.toLowerCase().includes('verify your age')) {
        this.notification.error(message);
        this.allowLeaveOnce = true;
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
        this.lastSavedSnapshot.set(this.formSnapshot());
        this.saveState.set('idle');
        this.loadCandidates(id);
        this.promptRecoverLocalDraft(id);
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
    this.scheduleFrom.set(
      ad.scheduleFrom ? ad.scheduleFrom.slice(0, 5) : this.siteConfig.value('default_schedule_from', ''),
    );
    this.scheduleTo.set(
      ad.scheduleTo ? ad.scheduleTo.slice(0, 5) : this.siteConfig.value('default_schedule_to', ''),
    );
    this.photoIds.set(ad.photoIds ?? []);
    this.coverPhotoId.set(ad.coverPhotoId ?? null);
    this.serviceIds.set(ad.serviceIds ?? []);
    this.modalityIds.set(ad.modalityIds ?? []);
    this.hairColor.set(ad.hairColor ?? '');
    this.heightCm.set(ad.heightCm ?? null);
    this.weightKg.set(ad.weightKg ?? null);
    this.orientation.set(ad.orientation ?? this.siteConfig.value('default_orientation', ''));
    this.bustCm.set(ad.bustCm ?? null);
    this.waistCm.set(ad.waistCm ?? null);
    this.hipsCm.set(ad.hipsCm ?? null);
  }

  private promptRecoverLocalDraft(id: string): void {
    const local = loadLocalDraft<Partial<AdPayload>>(
      this.draftAccountKey(),
      this.draftProfileKey(),
      id,
    );
    if (!local) {
      return;
    }
    this.dialog
      .openConfirmation(
        '¿Recuperar cambios sin guardar?',
        'Encontramos cambios locales de este anuncio que no se guardaron. ¿Quieres recuperarlos?',
        'Recuperar',
        'Descartar',
        'info',
      )
      .subscribe((recover) => {
        if (recover) {
          this.applyDraftPayload(local.payload);
          this.templateFeedback.set('Cambios locales recuperados. Revísalos y guarda para conservarlos.');
        } else {
          clearLocalDraft(this.draftAccountKey(), this.draftProfileKey(), id);
        }
      });
  }

  private draftAccountKey(): string {
    const user = this.auth.getCurrentUser();
    return user?.accountId != null ? String(user.accountId) : (user?.email ?? 'anon');
  }

  private draftProfileKey(): string {
    return String(this.profileId() ?? 'none');
  }

  private isLimitError(message: string): boolean {
    const normalized = message.toLowerCase();
    return normalized.includes('anuncios activos') || normalized.includes('active ads');
  }

  private applyDraftPayload(payload: AdPayload): void {
    if (payload.profileId != null) this.profileId.set(payload.profileId);
    if (payload.title != null) this.title.set(payload.title);
    if (payload.city !== undefined) this.city.set(payload.city ?? '');
    if (payload.zoneSlug != null) this.zoneSlug.set(payload.zoneSlug);
    if (payload.summary != null) this.summary.set(payload.summary);
    if (payload.description != null) this.description.set(payload.description);
    if (payload.priceFrom !== undefined) {
      this.priceFrom.set(payload.priceFrom != null ? String(payload.priceFrom) : '');
    }
    if (payload.availableAllDay != null) this.availableAllDay.set(payload.availableAllDay);
    if (payload.scheduleFrom !== undefined) this.scheduleFrom.set(payload.scheduleFrom ?? '');
    if (payload.scheduleTo !== undefined) this.scheduleTo.set(payload.scheduleTo ?? '');
    if (payload.photoIds) this.photoIds.set(payload.photoIds);
    if (payload.coverPhotoId !== undefined) this.coverPhotoId.set(payload.coverPhotoId);
    if (payload.serviceIds) this.serviceIds.set(payload.serviceIds);
    if (payload.modalityIds) this.modalityIds.set(payload.modalityIds);
    if (payload.hairColor !== undefined) this.hairColor.set(payload.hairColor ?? '');
    if (payload.heightCm !== undefined) this.heightCm.set(payload.heightCm);
    if (payload.weightKg !== undefined) this.weightKg.set(payload.weightKg);
    if (payload.orientation != null) this.orientation.set(payload.orientation);
    if (payload.bustCm !== undefined) this.bustCm.set(payload.bustCm);
    if (payload.waistCm !== undefined) this.waistCm.set(payload.waistCm);
    if (payload.hipsCm !== undefined) this.hipsCm.set(payload.hipsCm);
    this.selectedTemplateId.set(null);
    this.undoSnapshot.set(null);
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
