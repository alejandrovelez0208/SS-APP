import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { CompletionCard } from '../../components/completion-card/completion-card';
import { ProfileStatusChip } from '../../components/profile-status-chip/profile-status-chip';
import { computeAdCompletion } from '../../constants/ad-completion';
import { AGENCY_MULTI_PROFILE_ENABLED } from '../../constants/feature-flags';
import { AdDto, PanelAdApiService } from '../../data-access/panel-ad-api.service';
import { ProfileStateService } from '../../data-access/profile-state.service';

const SECTION_ICONS: Record<string, string> = {
  title: 'campaign',
  zone: 'location_on',
  summary: 'short_text',
  description: 'notes',
  photos: 'photo_library',
  price: 'payments',
  services: 'room_service',
  modalities: 'place',
  schedule: 'schedule',
};

const SECTION_TARGETS: Record<string, { step: number; focus: string }> = {
  title: { step: 1, focus: 'title' },
  zone: { step: 1, focus: 'zone' },
  summary: { step: 2, focus: 'summary' },
  description: { step: 2, focus: 'description' },
  photos: { step: 3, focus: 'photos' },
  price: { step: 2, focus: 'price' },
  services: { step: 2, focus: 'services' },
  modalities: { step: 2, focus: 'modalities' },
  schedule: { step: 2, focus: 'schedule' },
};

type VisibilityState = 'empty' | 'visible' | 'review' | 'paused' | 'draft';

@Component({
  selector: 'app-panel-overview',
  imports: [CompletionCard, MatButtonModule, MatIconModule, ProfileStatusChip, RouterLink],
  templateUrl: './overview.html',
  styleUrls: ['../../styles/panel-page.css', './overview.css'],
})
export class Overview implements OnInit {
  private readonly state = inject(ProfileStateService);
  private readonly adsApi = inject(PanelAdApiService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  readonly account = this.state.account;
  readonly profile = this.state.selectedProfile;
  readonly isAgency = this.state.isAgency;
  readonly planName = this.state.planName;
  readonly canAddProfile = this.state.canAddProfile;
  readonly multiProfileEnabled = AGENCY_MULTI_PROFILE_ENABLED;

  readonly ads = signal<AdDto[]>([]);
  readonly adsLoading = signal(true);
  readonly selectedAdId = this.state.selectedAdId;
  readonly selectedAdTitle = computed(() => this.primaryAd()?.title ?? '');

  // Todas las cuentas (incluidas agencias con varios perfiles) deben poder
  // elegir cualquier anuncio desde Resumen; no solo los del perfil seleccionado.
  readonly availableAds = computed(() => this.ads());

  constructor() {
    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const raw = params.get('ad');
      if (raw === null) {
        return;
      }
      const id = Number(raw);
      if (Number.isInteger(id) && id > 0) {
        this.state.selectAd(id);
      } else {
        this.state.selectAd(null);
      }
    });
  }

  readonly primaryAd = computed(() => {
    const available = this.availableAds();
    const selectedId = this.selectedAdId();
    const selected = available.find((ad) => ad.id === selectedId);
    if (selected) {
      return selected;
    }
    const profileId = this.profile()?.id;
    return (
      (profileId
        ? available.find((ad) => String(ad.profileId) === String(profileId))
        : null) ??
      available[0] ??
      null
    );
  });
  readonly showAdSelector = computed(() => this.availableAds().length > 1);
  readonly adCompletion = computed(() => computeAdCompletion(this.primaryAd()));
  readonly adEditRoute = computed(() => {
    const ad = this.primaryAd();
    return ad ? ['/panel', 'anuncios', String(ad.id), 'edit'] : ['/panel', 'anuncios', 'new'];
  });
  readonly previewRoute = computed(() => {
    const ad = this.primaryAd();
    return ad ? ['/preview', 'listings', String(ad.id)] : ['/panel', 'anuncios'];
  });

  sectionStep(key: string): number {
    return SECTION_TARGETS[key]?.step ?? 1;
  }

  sectionFocus(key: string): string {
    return SECTION_TARGETS[key]?.focus ?? key;
  }
  readonly adSections = computed(() =>
    this.adCompletion().sections.map((section) => ({
      ...section,
      icon: SECTION_ICONS[section.key] ?? 'edit',
    })),
  );

  readonly visibility = computed<VisibilityState>(() => {
    const ad = this.primaryAd();
    if (!ad) {
      return 'empty';
    }
    switch (ad.status) {
      case 'ACTIVE':
        return 'visible';
      case 'PENDING_REVIEW':
        return 'review';
      case 'PAUSED':
        return 'paused';
      default:
        return 'draft';
    }
  });

  readonly visibilityIcon = computed(() => {
    switch (this.visibility()) {
      case 'visible':
        return 'visibility';
      case 'review':
        return 'hourglass_top';
      case 'paused':
        return 'pause_circle';
      case 'empty':
        return 'add_circle';
      default:
        return 'visibility_off';
    }
  });

  readonly guideTitle = computed(() => {
    switch (this.visibility()) {
      case 'visible':
        return this.adCompletion().percent === 100
          ? 'Tu anuncio está publicado y completo'
          : 'Tu anuncio está publicado';
      case 'review':
        return 'Tu anuncio está en revisión';
      case 'paused':
        return 'Tu anuncio está pausado';
      case 'empty':
        return 'Tu anuncio aún no existe';
      default:
        return 'Tu anuncio no es visible todavía';
    }
  });

  readonly guideText = computed(() => {
    switch (this.visibility()) {
      case 'visible':
        return this.adCompletion().percent === 100
          ? 'Los clientes ya pueden encontrarte en el directorio.'
          : 'Ya eres visible. Completa los datos pendientes para mostrar tu anuncio mejor.';
      case 'review':
        return 'Cuando lo aprobemos aparecerá en el directorio. Mientras tanto, revisa que esté completo.';
      case 'paused':
        return 'No es visible públicamente. Reanúdalo desde Mis anuncios cuando quieras.';
      case 'empty':
        return 'Tu perfil está creado, pero no aparecerá en el directorio hasta que crees y publiques un anuncio.';
      default:
        return 'Completa los datos pendientes y publícalo para aparecer en el directorio.';
    }
  });

  readonly guideCta = computed(() => {
    switch (this.visibility()) {
      case 'visible':
        return this.adCompletion().percent === 100 ? 'Ver como visitante' : 'Mejorar anuncio';
      case 'review':
        return 'Revisar anuncio';
      case 'paused':
        return 'Ir a Mis anuncios';
      case 'empty':
        return 'Crear mi primer anuncio';
      default:
        return 'Completar y publicar';
    }
  });

  readonly guideRoute = computed(() => {
    if (this.visibility() === 'paused') {
      return ['/panel', 'anuncios'];
    }
    if (this.visibility() === 'visible' && this.adCompletion().percent === 100) {
      return this.previewRoute();
    }
    return this.adEditRoute();
  });

  readonly doneMessage = computed(() =>
    this.visibility() === 'visible'
      ? 'Tu anuncio está publicado y completo.'
      : 'Tu anuncio tiene todos los datos. Publícalo para que sea visible.',
  );

  readonly firstName = computed(() => this.account()?.userName ?? 'there');

  selectAd(ad: AdDto): void {
    this.state.selectAd(ad.id);
    this.syncQueryParam(ad.id);
  }

  isActiveAd(id: number): boolean {
    return this.primaryAd()?.id === id;
  }

  completionFor(ad: AdDto): number {
    return computeAdCompletion(ad).percent;
  }

  statusLabel(status: string): string {
    switch (status) {
      case 'ACTIVE':
        return 'Publicado';
      case 'PAUSED':
        return 'Pausado';
      case 'PENDING_REVIEW':
        return 'En revisión';
      case 'REJECTED':
        return 'Rechazado';
      default:
        return 'Borrador';
    }
  }

  ngOnInit(): void {
    this.adsApi.list().subscribe({
      next: (list) => {
        const ads = list.ads.map((item) => item.ad);
        this.ads.set(ads);
        this.ensureValidSelection(ads);
        this.adsLoading.set(false);
      },
      error: () => {
        this.ads.set([]);
        this.ensureValidSelection([]);
        this.adsLoading.set(false);
      },
    });
  }

  private ensureValidSelection(ads: AdDto[]): void {
    const selectedId = this.selectedAdId();
    if (selectedId === null) {
      return;
    }
    if (ads.some((ad) => ad.id === selectedId)) {
      return;
    }
    this.state.selectAd(null);
    this.syncQueryParam(null);
  }

  private syncQueryParam(id: number | null): void {
    const currentRaw = this.route.snapshot.queryParamMap.get('ad');
    const current = currentRaw === null || currentRaw === '' ? null : Number(currentRaw);
    if (current === id) {
      return;
    }
    void this.router.navigate([], {
      relativeTo: this.route,
      queryParams: { ad: id },
      queryParamsHandling: 'merge',
      replaceUrl: true,
    });
  }
}
