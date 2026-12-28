import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { FormsModule } from '@angular/forms';
import { NotificationService } from '@shared/services/notification/notification.service';
import { DialogService } from '@shared/services/dialog/dialog.service';
import {
  AdminPaymentOrder,
  AdminPaymentsApiService,
  AdminPlanOption,
} from '../../data-access/admin-payments-api.service';

@Component({
  selector: 'app-admin-payments',
  imports: [
    DatePipe,
    DecimalPipe,
    FormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
  ],
  templateUrl: './payments.html',
  styleUrls: ['../../styles/admin-page.css', '../../styles/admin-material.css', './payments.css'],
})
export class AdminPayments implements OnInit, OnDestroy {
  private readonly api = inject(AdminPaymentsApiService);
  private readonly notification = inject(NotificationService);
  private readonly dialog = inject(DialogService);

  readonly orders = signal<AdminPaymentOrder[]>([]);
  readonly plans = signal<AdminPlanOption[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly status = signal('PENDING');
  readonly statuses = ['PENDING', 'APPROVED', 'REJECTED', 'ALL'];
  readonly savingId = signal<number | null>(null);
  readonly proofUrl = signal<string | null>(null);
  readonly proofOrderId = signal<number | null>(null);
  readonly accountId = signal('');
  readonly planCode = signal('');
  readonly assigning = signal(false);

  ngOnInit(): void {
    this.load();
    this.api.listPlans().subscribe({
      next: (plans) => this.plans.set(plans.filter((plan) => plan.active !== false)),
      error: () => this.plans.set([]),
    });
  }

  ngOnDestroy(): void {
    this.revokeProof();
  }

  load(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.listOrders(this.status()).subscribe({
      next: (orders) => {
        this.orders.set(orders);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('No se pudieron cargar los pedidos.');
        this.loading.set(false);
      },
    });
  }

  decide(order: AdminPaymentOrder, approved: boolean): void {
    if (!approved) {
      this.dialog
        .openReason({
          title: 'Rechazar pedido',
          message: 'El motivo será visible para el anunciante.',
          label: 'Motivo del rechazo',
          placeholder: 'Ej. Comprobante ilegible',
          required: true,
          confirmText: 'Rechazar pedido',
        })
        .subscribe((note) => {
          if (note === undefined) {
            return;
          }
          this.sendDecision(order, false, note);
        });
      return;
    }
    this.sendDecision(order, true);
  }

  private sendDecision(order: AdminPaymentOrder, approved: boolean, note?: string): void {
    this.savingId.set(order.id);
    this.api.decide(order.id, approved, note).subscribe({
      next: () => {
        this.savingId.set(null);
        this.notification.success(
          approved
            ? order.orderType === 'PLAN'
              ? 'Plan activado para la cuenta.'
              : 'Créditos acreditados.'
            : 'Pedido rechazado.',
        );
        this.load();
      },
      error: (error: unknown) => {
        this.savingId.set(null);
        this.notification.error(this.errorMessage(error, 'No se pudo actualizar el pedido.'));
      },
    });
  }

  viewProof(order: AdminPaymentOrder): void {
    this.revokeProof();
    this.proofOrderId.set(order.id);
    this.api.proof(order.id).subscribe({
      next: (blob) => this.proofUrl.set(URL.createObjectURL(blob)),
      error: () => {
        this.proofOrderId.set(null);
        this.notification.error('No se pudo cargar el comprobante.');
      },
    });
  }

  assignPlan(): void {
    const accountId = Number(this.accountId());
    if (!Number.isInteger(accountId) || accountId <= 0 || !this.planCode()) {
      this.notification.error('Indica cuenta y plan.');
      return;
    }
    this.assigning.set(true);
    this.api.assignPlan(accountId, this.planCode()).subscribe({
      next: () => {
        this.assigning.set(false);
        this.notification.success('Plan asignado manualmente.');
      },
      error: (error: unknown) => {
        this.assigning.set(false);
        this.notification.error(this.errorMessage(error, 'No se pudo asignar el plan.'));
      },
    });
  }

  statusLabel(status: string): string {
    return status === 'PENDING'
      ? 'Pendiente'
      : status === 'APPROVED'
        ? 'Aprobado'
        : status === 'REJECTED'
          ? 'Rechazado'
          : status;
  }

  typeLabel(order: AdminPaymentOrder): string {
    if (order.orderType === 'PLAN') {
      return `Plan ${order.planCode ?? ''} · ${order.periodMonths} mes(es)`;
    }
    return `${order.credits} créditos`;
  }

  private revokeProof(): void {
    const url = this.proofUrl();
    if (url) {
      URL.revokeObjectURL(url);
    }
    this.proofUrl.set(null);
    this.proofOrderId.set(null);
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
    }
    return fallback;
  }
}
