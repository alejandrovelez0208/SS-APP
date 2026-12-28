import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { ActivatedRoute } from '@angular/router';
import { AuthSessionService } from '@core/auth/auth-session.service';
import { SiteConfigService } from '@core/config/site-config.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { PanelOrdersList } from '../../components/orders-list/orders-list';
import { FinanceApiService, PaymentOrder, PublicPlan } from '../../data-access/finance-api.service';
import {
  PLAN_PERIOD_OPTIONS,
  PROOF_ACCEPT,
  planAudience,
  planTotal,
  validatePlanOrder,
  validateProofFile,
} from '../../data-access/plan-order-rules';
import { Subscription, SubscriptionApiService } from '../../data-access/subscription-api.service';

@Component({
  selector: 'app-panel-plan',
  imports: [
    CurrencyPipe,
    DatePipe,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    PanelOrdersList,
  ],
  templateUrl: './plan.html',
  styleUrls: [
    '../../styles/panel-page.css',
    '../../styles/panel-material.css',
    './plan.css',
  ],
})
export class PanelPlan implements OnInit {
  private readonly api = inject(FinanceApiService);
  private readonly subscriptionApi = inject(SubscriptionApiService);
  private readonly auth = inject(AuthSessionService);
  private readonly route = inject(ActivatedRoute);
  private readonly notification = inject(NotificationService);
  readonly siteConfig = inject(SiteConfigService);

  private readonly requestedPlanCode =
    (this.route.snapshot.queryParamMap.get('plan') ?? '').trim().toUpperCase();
  readonly accountType = this.auth.getCurrentUser()?.accountType ?? null;

  readonly plans = signal<PublicPlan[]>([]);
  readonly orders = signal<PaymentOrder[]>([]);
  readonly subscription = signal<Subscription | null>(null);
  readonly loadingPlans = signal(true);
  readonly plansError = signal<string | null>(null);
  readonly selectedPlanCode = signal('');
  readonly periodMonths = signal(1);
  readonly note = signal('');
  readonly proofFile = signal<File | null>(null);
  readonly proofError = signal<string | null>(null);
  readonly formError = signal<string | null>(null);
  readonly confirmation = signal<string | null>(null);
  readonly ordering = signal(false);
  private readonly proofInput = signal<HTMLInputElement | null>(null);
  private initialPlanCode = '';

  readonly periods = PLAN_PERIOD_OPTIONS;
  readonly proofAccept = PROOF_ACCEPT;

  readonly planOptions = computed(() => {
    const paid = this.plans().filter((plan) => plan.priceCop > 0 && plan.active !== false);
    const matching = paid.filter((plan) => planAudience(plan) === this.accountType);
    const selected = paid.find((plan) => plan.code === this.selectedPlanCode());
    if (selected && !matching.includes(selected)) {
      return [...matching, selected];
    }
    return matching;
  });

  readonly selectedPlan = computed<PublicPlan | null>(
    () => this.plans().find((plan) => plan.code === this.selectedPlanCode()) ?? null,
  );

  readonly total = computed(() => {
    const plan = this.selectedPlan();
    return plan ? planTotal(plan, this.periodMonths()) : 0;
  });

  readonly pendingPlanOrder = computed(
    () => this.orders().find((order) => order.orderType === 'PLAN' && order.status === 'PENDING') ?? null,
  );

  readonly audienceError = computed(() => {
    const plan = this.selectedPlan();
    if (!plan) {
      return null;
    }
    if (this.accountType !== 'INDEPENDENT' && this.accountType !== 'AGENCY') {
      return 'Solo las cuentas de anunciantes pueden contratar un plan.';
    }
    if (planAudience(plan) !== this.accountType) {
      const label = this.accountType === 'AGENCY' ? 'agencia' : 'independiente';
      return `El plan ${plan.name} no corresponde a tu tipo de cuenta (${label}).`;
    }
    return null;
  });

  readonly canSubmit = computed(
    () =>
      !!this.selectedPlan() &&
      !this.audienceError() &&
      !this.pendingPlanOrder() &&
      !!this.proofFile() &&
      !this.ordering(),
  );

  ngOnInit(): void {
    this.loadPlans();
    this.refreshOrders();
    this.subscriptionApi.getMySubscription().subscribe({
      next: (subscription) => this.subscription.set(subscription),
      error: () => this.subscription.set(null),
    });
  }

  loadPlans(): void {
    this.loadingPlans.set(true);
    this.plansError.set(null);
    this.api.plans().subscribe({
      next: (plans) => {
        this.plans.set(plans);
        this.loadingPlans.set(false);
        const requested = plans.find(
          (plan) =>
            plan.priceCop > 0 &&
            plan.active !== false &&
            plan.code.toUpperCase() === this.requestedPlanCode,
        );
        const fallback = plans.find(
          (plan) =>
            plan.priceCop > 0 &&
            plan.active !== false &&
            planAudience(plan) === this.accountType,
        );
        const initialCode = (requested ?? fallback)?.code ?? '';
        this.initialPlanCode = initialCode;
        this.selectedPlanCode.set(initialCode);
      },
      error: () => {
        this.loadingPlans.set(false);
        this.plansError.set('No pudimos cargar los planes. Intenta de nuevo.');
      },
    });
  }

  selectPlan(value: string): void {
    this.selectedPlanCode.set(value);
    this.formError.set(null);
    this.confirmation.set(null);
  }

  selectPeriod(value: number): void {
    this.periodMonths.set(Number(value));
    this.formError.set(null);
  }

  onNote(event: Event): void {
    this.note.set((event.target as HTMLTextAreaElement).value);
  }

  onProof(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.proofInput.set(input);
    this.confirmation.set(null);
    this.formError.set(null);
    const file = input.files?.[0] ?? null;
    if (!file) {
      this.proofFile.set(null);
      this.proofError.set(null);
      return;
    }
    const error = validateProofFile(file);
    this.proofError.set(error);
    this.proofFile.set(error ? null : file);
  }

  submit(): void {
    const plan = this.selectedPlan();
    const file = this.proofFile();
    const error = validatePlanOrder({
      plan,
      accountType: this.accountType,
      periodMonths: this.periodMonths(),
      proof: file,
      hasPendingPlanOrder: !!this.pendingPlanOrder(),
    });
    if (error) {
      this.formError.set(error);
      this.notification.error(error);
      return;
    }
    if (!plan || !file) {
      return;
    }
    this.ordering.set(true);
    this.formError.set(null);
    this.confirmation.set(null);
    this.api.createPlanOrder(plan.code, this.periodMonths(), file, this.note()).subscribe({
      next: () => {
        this.ordering.set(false);
        this.proofFile.set(null);
        this.proofError.set(null);
        this.note.set('');
        this.periodMonths.set(1);
        this.selectedPlanCode.set(this.initialPlanCode);
        this.formError.set(null);
        const input = this.proofInput();
        if (input) {
          input.value = '';
        }
        this.confirmation.set(
          'Pedido de plan creado. Quedará pendiente hasta que la administración verifique el comprobante.',
        );
        this.notification.success('Pedido de plan enviado.');
        this.refreshOrders();
      },
      error: (error: unknown) => {
        this.ordering.set(false);
        const message = this.errorMessage(error, 'No se pudo enviar el pedido de plan.');
        this.formError.set(message);
        this.notification.error(message);
      },
    });
  }

  planLabel(code: string | null | undefined): string {
    const normalized = (code ?? '').toUpperCase();
    return (
      this.plans().find((plan) => plan.code.toUpperCase() === normalized)?.name ??
      code ??
      'Plan'
    );
  }

  subscriptionStatusLabel(status: string): string {
    switch ((status || '').toUpperCase()) {
      case 'ACTIVE':
        return 'Activo';
      case 'TRIAL':
        return 'Prueba';
      case 'PENDING':
        return 'Pendiente';
      case 'CANCELLED':
      case 'CANCELED':
        return 'Cancelado';
      case 'EXPIRED':
        return 'Vencido';
      default:
        return status || '';
    }
  }

  private refreshOrders(): void {
    this.api.myOrders().subscribe({
      next: (orders) => this.orders.set(orders),
      error: (error: unknown) => console.error('Error loading orders', error),
    });
  }

  private errorMessage(error: unknown, fallback: string): string {
    if (error && typeof error === 'object' && 'error' in error) {
      const body = (error as { error?: unknown }).error;
      if (body && typeof body === 'object' && 'error' in body) {
        const message = (body as { error?: unknown }).error;
        if (typeof message === 'string' && message.trim()) {
          return message.trim();
        }
      }
      if (typeof body === 'string' && body.trim()) {
        return body.trim();
      }
    }
    return fallback;
  }
}
