import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { NotificationService } from '@shared/services/notification/notification.service';
import { DialogService } from '@shared/services/dialog/dialog.service';
import { CurrencyInputDirective } from '@shared/directives/currency-input.directive';
import { parseCop } from '@shared/utils/currency-format';
import {
  AdminAdTemplate,
  AdminAppOption,
  AdminBoostOption,
  AdminLegalDocument,
  AdminPlan,
  AdminPlanUpdate,
  AdminSiteApiService,
} from '../../data-access/admin-site-api.service';

const SETTING_LABELS: Record<string, string> = {
  brand_name: 'Nombre de la marca',
  brand_logo_text: 'Texto del logo',
  brand_logo_url: 'URL del logo',
  support_whatsapp: 'WhatsApp de soporte',
  default_currency: 'Moneda por defecto',
  default_country: 'País por defecto',
  default_phone_code: 'Prefijo telefónico por defecto',
  default_schedule_from: 'Horario por defecto (desde)',
  default_schedule_to: 'Horario por defecto (hasta)',
  default_min_rate: 'Tarifa mínima por defecto',
  default_orientation: 'Orientación por defecto',
  default_city_hint: 'Ciudad sugerida en búsqueda',
  directory_eyebrow: 'Directorio: antetítulo',
  directory_title: 'Directorio: título',
  directory_description: 'Directorio: descripción',
  directory_verified_badge: 'Directorio: etiqueta verificados',
  directory_updated_badge: 'Directorio: etiqueta actualización',
  zone_eyebrow: 'Zona: antetítulo',
  zone_title_template: 'Zona: título (usa {zone})',
  zone_verified_badge: 'Zona: etiqueta verificados',
  zone_notice: 'Zona: aviso de pocos perfiles',
  zone_new_label: 'Zona: etiqueta nuevo',
  catalog_new_threshold: 'Umbral de perfiles para etiqueta nuevo',
  catalog_index_threshold: 'Umbral de perfiles para indexar',
  analytics_period_days: 'Periodo de analítica (días)',
  clean_history_months: 'Meses de historial limpio',
  benchmark_min_profiles: 'Mínimo de perfiles para benchmark',
  guarantee_enabled: 'Garantía activada (true/false)',
  guarantee_min_contacts: 'Garantía: mínimo de clics',
  guarantee_period_days: 'Garantía: periodo (días)',
  guarantee_credits: 'Garantía: créditos devueltos',
  verification_age_pass_min: 'Edad mínima estimada para aprobar',
  verification_consent_version: 'Versión de consentimiento de verificación',
  verification_required_checks: 'Checks mínimos de Didit (separados por coma)',
  terms_version: 'Versión de términos y privacidad',
  payment_methods: 'Métodos de pago',
  payment_instructions: 'Instrucciones de pago',
  age_gate_leave_url: 'URL de salida de la barrera de edad',
  minimum_age: 'Edad mínima',
  ad_editor_placeholder: 'Placeholder del título del anuncio',
  internal_traffic_user_agents: 'User agents internos/monitoreo excluidos (separados por coma)',
  ads_new_days: 'Días que dura la etiqueta "Nueva"',
  reports_rate_limit_per_hour: 'Reportes públicos por hora (por IP)',
  whatsapp_message_template: 'Plantilla de mensaje de WhatsApp',
  whatsapp_weekly_template: 'Plantilla semanal de WhatsApp',
};

@Component({
  selector: 'app-admin-content',
  imports: [CurrencyInputDirective, MatButtonModule, MatIconModule],
  templateUrl: './content.html',
  styleUrls: ['../../styles/admin-page.css', '../../styles/admin-material.css', './content.css'],
})
export class AdminContent implements OnInit {
  private readonly api = inject(AdminSiteApiService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(DialogService);

  readonly loading = signal(false);
  readonly settings = signal<Record<string, string>>({});
  readonly settingsKeys = signal<string[]>([]);
  readonly plans = signal<AdminPlan[]>([]);
  readonly legal = signal<AdminLegalDocument[]>([]);
  readonly templates = signal<AdminAdTemplate[]>([]);
  readonly boostOptions = signal<AdminBoostOption[]>([]);
  readonly options = signal<AdminAppOption[]>([]);

  ngOnInit(): void {
    this.loadAll();
  }

  loadAll(): void {
    this.loading.set(true);
    let pending = 6;
    const done = () => {
      pending -= 1;
      if (pending <= 0) {
        this.loading.set(false);
      }
    };
    const fail = (message: string) => (error: unknown) => {
      console.error(message, error);
      this.notification.error(message);
      done();
    };

    this.api.getSettings().subscribe({
      next: (settings) => {
        this.settings.set({ ...settings });
        this.settingsKeys.set(Object.keys(settings).sort());
        done();
      },
      error: fail('No se pudo cargar la configuración del sitio.'),
    });
    this.api.listPlans().subscribe({
      next: (plans) => {
        this.plans.set(plans);
        done();
      },
      error: fail('No se pudieron cargar los planes.'),
    });
    this.api.listLegal().subscribe({
      next: (docs) => {
        this.legal.set(docs);
        done();
      },
      error: fail('No se pudo cargar el contenido legal.'),
    });
    this.api.listTemplates().subscribe({
      next: (items) => {
        this.templates.set(items);
        done();
      },
      error: fail('No se pudieron cargar las plantillas.'),
    });
    this.api.listBoostOptions().subscribe({
      next: (items) => {
        this.boostOptions.set(items);
        done();
      },
      error: fail('No se pudieron cargar las opciones de boost.'),
    });
    this.api.listOptions().subscribe({
      next: (items) => {
        this.options.set(items);
        done();
      },
      error: fail('No se pudieron cargar las opciones de la aplicación.'),
    });
  }

  settingLabel(key: string): string {
    return SETTING_LABELS[key] ?? key;
  }

  isLongSetting(key: string): boolean {
    return /description|instructions|notice|template|placeholder/i.test(key);
  }

  setSetting(key: string, event: Event): void {
    const value = (event.target as HTMLInputElement | HTMLTextAreaElement).value;
    this.settings.update((current) => ({ ...current, [key]: value }));
  }

  isCurrencySetting(key: string): boolean {
    return key === 'default_min_rate';
  }

  currencySettingValue(key: string): number | null {
    return parseCop(this.settings()[key]);
  }

  setCurrencySetting(key: string, value: number | null): void {
    this.settings.update((current) => ({
      ...current,
      [key]: value === null ? '' : String(value),
    }));
  }

  saveSettings(): void {
    this.api.updateSettings(this.settings()).subscribe({
      next: (settings) => {
        this.settings.set({ ...settings });
        this.settingsKeys.set(Object.keys(settings).sort());
        this.notification.success('Configuración guardada.');
      },
      error: (error: unknown) => {
        console.error('Error saving settings', error);
        this.notification.error('No se pudo guardar la configuración.');
      },
    });
  }

  patchPlan(code: string, field: keyof AdminPlan, value: unknown): void {
    this.plans.update((plans) =>
      plans.map((plan) => (plan.code === code ? { ...plan, [field]: value } : plan)),
    );
  }

  planInput(code: string, field: keyof AdminPlan, event: Event, numeric = false): void {
    const raw = (event.target as HTMLInputElement).value;
    this.patchPlan(code, field, numeric ? Number(raw) : raw);
  }

  setPlanPrice(code: string, value: number | null): void {
    this.patchPlan(code, 'priceCop', value ?? 0);
  }

  planCheck(code: string, field: keyof AdminPlan, event: Event): void {
    this.patchPlan(code, field, (event.target as HTMLInputElement).checked);
  }

  savePlan(plan: AdminPlan): void {
    const payload: AdminPlanUpdate = {
      name: plan.name,
      priceCop: plan.priceCop,
      maxProfiles: plan.maxProfiles,
      includedBoosts: plan.includedBoosts,
      maxPhotos: plan.maxPhotos,
      analytics: plan.analytics,
      audience: plan.audience || 'INDEPENDENT',
      active: plan.active,
      features: plan.features ?? '',
      featured: plan.featured ?? false,
      ctaLabel: plan.ctaLabel ?? '',
      ctaRoute: plan.ctaRoute ?? '',
    };
    this.api.updatePlan(plan.code, payload).subscribe({
      next: (updated) => {
        this.plans.update((plans) =>
          plans.map((item) => (item.code === plan.code ? { ...item, ...updated, active: payload.active } : item)),
        );
        this.notification.success(`Plan ${plan.code} guardado.`);
      },
      error: (error: unknown) => {
        console.error('Error saving plan', error);
        this.notification.error('No se pudo guardar el plan.');
      },
    });
  }

  patchLegal(slug: string, field: keyof AdminLegalDocument, value: unknown): void {
    this.legal.update((docs) =>
      docs.map((doc) => (doc.slug === slug ? { ...doc, [field]: value } : doc)),
    );
  }

  legalInput(slug: string, field: keyof AdminLegalDocument, event: Event): void {
    this.patchLegal(slug, field, (event.target as HTMLInputElement | HTMLTextAreaElement).value);
  }

  legalCheck(slug: string, event: Event): void {
    this.patchLegal(slug, 'active', (event.target as HTMLInputElement).checked);
  }

  saveLegal(doc: AdminLegalDocument): void {
    this.api
      .upsertLegal(doc.slug, {
        title: doc.title,
        body: doc.body,
        version: doc.version,
        active: doc.active,
      })
      .subscribe({
        next: (saved) => {
          this.legal.update((docs) => docs.map((item) => (item.slug === doc.slug ? saved : item)));
          this.notification.success(`Documento ${doc.slug} guardado.`);
        },
        error: (error: unknown) => {
          console.error('Error saving legal document', error);
          this.notification.error('No se pudo guardar el documento.');
        },
      });
  }

  addLegal(): void {
    this.dialog
      .openReason({
        title: 'Nuevo documento legal',
        label: 'Slug del documento',
        placeholder: 'Ej. cookies',
        required: true,
        confirmText: 'Crear documento',
      })
      .subscribe((slug) => {
        if (!slug) {
          return;
        }
        const normalized = slug.toLowerCase();
        const doc: AdminLegalDocument = {
          slug: normalized,
          title: normalized,
          body: '',
          version: 'v1',
          active: true,
        };
        this.legal.update((docs) => [...docs, doc]);
      });
  }

  patchTemplate(id: number, field: keyof AdminAdTemplate, value: unknown): void {
    this.templates.update((items) =>
      items.map((item) => (item.id === id ? { ...item, [field]: value } : item)),
    );
  }

  templateInput(id: number, field: keyof AdminAdTemplate, event: Event): void {
    const raw = (event.target as HTMLInputElement | HTMLTextAreaElement).value;
    this.patchTemplate(id, field, field === 'sortOrder' ? Number(raw) : raw);
  }

  templateCheck(id: number, event: Event): void {
    this.patchTemplate(id, 'active', (event.target as HTMLInputElement).checked);
  }

  saveTemplate(template: AdminAdTemplate): void {
    this.api
      .updateTemplate(template.id, {
        title: template.title,
        summary: template.summary,
        description: template.description,
        sortOrder: template.sortOrder,
        active: template.active,
      })
      .subscribe({
        next: (saved) => {
          this.templates.update((items) => items.map((item) => (item.id === saved.id ? saved : item)));
          this.notification.success('Plantilla guardada.');
        },
        error: (error: unknown) => {
          console.error('Error saving template', error);
          this.notification.error('No se pudo guardar la plantilla.');
        },
      });
  }

  addTemplate(): void {
    this.api
      .createTemplate({
        title: 'Nueva plantilla',
        summary: 'Resumen de la plantilla',
        description: 'Descripción de la plantilla',
        sortOrder: this.templates().length + 1,
        active: true,
      })
      .subscribe({
        next: (created) => {
          this.templates.update((items) => [...items, created]);
          this.notification.success('Plantilla creada.');
        },
        error: (error: unknown) => {
          console.error('Error creating template', error);
          this.notification.error('No se pudo crear la plantilla.');
        },
      });
  }

  deleteTemplate(template: AdminAdTemplate): void {
    this.dialog
      .openConfirmation(
        'Eliminar plantilla',
        `¿Eliminar la plantilla "${template.title}"?`,
        'Eliminar',
        'Cancelar',
        'danger',
      )
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }
        this.api.deleteTemplate(template.id).subscribe({
          next: () => {
            this.templates.update((items) => items.filter((item) => item.id !== template.id));
            this.notification.success('Plantilla eliminada.');
          },
          error: (error: unknown) => {
            console.error('Error deleting template', error);
            this.notification.error('No se pudo eliminar la plantilla.');
          },
        });
      });
  }

  patchBoost(id: number, field: keyof AdminBoostOption, value: unknown): void {
    this.boostOptions.update((items) =>
      items.map((item) => (item.id === id ? { ...item, [field]: value } : item)),
    );
  }

  boostInput(id: number, field: keyof AdminBoostOption, event: Event): void {
    const raw = (event.target as HTMLInputElement).value;
    this.patchBoost(id, field, field === 'days' || field === 'credits' || field === 'sortOrder' ? Number(raw) : raw);
  }

  boostCheck(id: number, event: Event): void {
    this.patchBoost(id, 'active', (event.target as HTMLInputElement).checked);
  }

  saveBoost(option: AdminBoostOption): void {
    this.api
      .updateBoostOption(option.id, {
        days: option.days,
        credits: option.credits,
        label: option.label,
        sortOrder: option.sortOrder,
        active: option.active,
      })
      .subscribe({
        next: (saved) => {
          this.boostOptions.update((items) => items.map((item) => (item.id === saved.id ? saved : item)));
          this.notification.success('Opción de boost guardada.');
        },
        error: (error: unknown) => {
          console.error('Error saving boost option', error);
          this.notification.error('No se pudo guardar la opción de boost.');
        },
      });
  }

  addBoost(): void {
    this.dialog
      .openReason({
        title: 'Nueva opción de boost',
        label: 'Duración en días',
        placeholder: 'Ej. 14',
        required: true,
        confirmText: 'Crear opción',
      })
      .subscribe((value) => {
        if (value === undefined) {
          return;
        }
        const days = Number(value);
        if (!Number.isFinite(days) || days < 1) {
          this.notification.error('Ingresa una duración válida en días.');
          return;
        }
        this.api
          .createBoostOption({
            days,
            credits: 1,
            label: `${days} days`,
            sortOrder: this.boostOptions().length + 1,
            active: true,
          })
          .subscribe({
            next: (created) => {
              this.boostOptions.update((items) => [...items, created]);
              this.notification.success('Opción de boost creada.');
            },
            error: (error: unknown) => {
              console.error('Error creating boost option', error);
              this.notification.error('No se pudo crear la opción de boost.');
            },
          });
      });
  }

  deleteBoost(option: AdminBoostOption): void {
    this.dialog
      .openConfirmation(
        'Eliminar opción de boost',
        `¿Eliminar la opción de ${option.days} días?`,
        'Eliminar',
        'Cancelar',
        'danger',
      )
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }
        this.api.deleteBoostOption(option.id).subscribe({
          next: () => {
            this.boostOptions.update((items) => items.filter((item) => item.id !== option.id));
            this.notification.success('Opción de boost eliminada.');
          },
          error: (error: unknown) => {
            console.error('Error deleting boost option', error);
            this.notification.error('No se pudo eliminar la opción de boost.');
          },
        });
      });
  }

  patchOption(id: number, field: keyof AdminAppOption, value: unknown): void {
    this.options.update((items) =>
      items.map((item) => (item.id === id ? { ...item, [field]: value } : item)),
    );
  }

  optionInput(id: number, field: keyof AdminAppOption, event: Event): void {
    const raw = (event.target as HTMLInputElement).value;
    this.patchOption(
      id,
      field,
      field === 'sortOrder' ? Number(raw) : field === 'description' || field === 'imageUrl' || field === 'icon' ? (raw || null) : raw,
    );
  }

  optionCheck(id: number, event: Event): void {
    this.patchOption(id, 'active', (event.target as HTMLInputElement).checked);
  }

  saveOption(option: AdminAppOption): void {
    this.api
      .updateOption(option.id, {
        groupCode: option.groupCode,
        optionValue: option.optionValue,
        label: option.label,
        description: option.description,
        imageUrl: option.imageUrl,
        icon: option.icon,
        sortOrder: option.sortOrder,
        active: option.active,
      })
      .subscribe({
        next: (saved) => {
          this.options.update((items) => items.map((item) => (item.id === saved.id ? saved : item)));
          this.notification.success('Opción guardada.');
        },
        error: (error: unknown) => {
          console.error('Error saving option', error);
          this.notification.error('No se pudo guardar la opción.');
        },
      });
  }

  addOption(): void {
    this.dialog
      .openReason({
        title: 'Nuevo valor de opción',
        label: 'Grupo (GENDER, ORIENTATION, HAIR_COLOR, DOCUMENT_TYPE, PROFILE_TYPE...)',
        required: true,
        confirmText: 'Continuar',
      })
      .subscribe((groupValue) => {
        if (!groupValue) {
          return;
        }
        const groupCode = groupValue.trim().toUpperCase();
        this.dialog
          .openReason({
            title: 'Nuevo valor de opción',
            message: `Grupo: ${groupCode}`,
            label: 'Valor interno',
            placeholder: 'Ej. OTHER',
            required: true,
            confirmText: 'Crear opción',
          })
          .subscribe((optionValueRaw) => {
            if (!optionValueRaw) {
              return;
            }
            const optionValue = optionValueRaw.trim();
            this.api
              .createOption({
                groupCode,
                optionValue,
                label: optionValue,
                description: null,
                imageUrl: null,
                icon: null,
                sortOrder: this.options().length + 1,
                active: true,
              })
              .subscribe({
                next: (created) => {
                  this.options.update((items) => [...items, created]);
                  this.notification.success('Opción creada.');
                },
                error: (error: unknown) => {
                  console.error('Error creating option', error);
                  this.notification.error('No se pudo crear la opción.');
                },
              });
          });
      });
  }

  deleteOption(option: AdminAppOption): void {
    this.dialog
      .openConfirmation(
        'Eliminar opción',
        `¿Eliminar la opción "${option.label}"?`,
        'Eliminar',
        'Cancelar',
        'danger',
      )
      .subscribe((confirmed) => {
        if (!confirmed) {
          return;
        }
        this.api.deleteOption(option.id).subscribe({
          next: () => {
            this.options.update((items) => items.filter((item) => item.id !== option.id));
            this.notification.success('Opción eliminada.');
          },
          error: (error: unknown) => {
            console.error('Error deleting option', error);
            this.notification.error('No se pudo eliminar la opción.');
          },
        });
      });
  }
}
