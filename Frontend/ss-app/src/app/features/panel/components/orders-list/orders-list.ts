import { CurrencyPipe, DatePipe } from '@angular/common';
import { Component, input } from '@angular/core';
import { PaymentOrder, PublicPlan } from '../../data-access/finance-api.service';

@Component({
  selector: 'app-panel-orders-list',
  imports: [CurrencyPipe, DatePipe],
  templateUrl: './orders-list.html',
  styleUrls: ['./orders-list.css'],
})
export class PanelOrdersList {
  readonly orders = input<PaymentOrder[]>([]);
  readonly plans = input<PublicPlan[]>([]);

  isPlan(order: PaymentOrder): boolean {
    return order.orderType === 'PLAN';
  }

  planName(order: PaymentOrder): string {
    if (!this.isPlan(order)) {
      return '';
    }
    const code = (order.planCode ?? '').toUpperCase();
    const plan = this.plans().find((item) => item.code.toUpperCase() === code);
    return plan?.name ?? order.planCode ?? 'Plan';
  }

  typeLabel(order: PaymentOrder): string {
    if (this.isPlan(order)) {
      const months = order.periodMonths ?? 1;
      return `Plan ${this.planName(order)} · ${months} ${months === 1 ? 'mes' : 'meses'}`;
    }
    return `${order.credits} créditos`;
  }

  statusLabel(status: string): string {
    switch ((status || '').toUpperCase()) {
      case 'PENDING':
        return 'Pendiente';
      case 'APPROVED':
      case 'ACTIVE':
        return 'Aprobado';
      case 'REJECTED':
        return 'Rechazado';
      case 'CANCELLED':
      case 'CANCELED':
        return 'Cancelado';
      case 'EXPIRED':
        return 'Vencido';
      default:
        return status || '';
    }
  }
}
