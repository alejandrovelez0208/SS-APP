import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatSelectModule } from '@angular/material/select';
import { NotificationService } from '@shared/services/notification/notification.service';
import { ProfileStateService } from '../../data-access/profile-state.service';
import {
  Boost,
  CreditPack,
  CreditSummary,
  FinanceApiService,
  PaymentOrder,
  PublicPlan,
} from '../../data-access/finance-api.service';

@Component({
  selector: 'app-panel-boosts',
  imports: [
    DatePipe,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatSelectModule,
  ],
  templateUrl: './boosts.html',
  styleUrls: [
    '../../styles/panel-page.css',
    '../../styles/panel-material.css',
    './boosts.css',
  ],
})
export class PanelBoosts implements OnInit {
  private readonly api = inject(FinanceApiService);
  private readonly state = inject(ProfileStateService);
  private readonly notification = inject(NotificationService);

  readonly balance = signal<CreditSummary | null>(null);
  readonly packs = signal<CreditPack[]>([]);
  readonly plans = signal<PublicPlan[]>([]);
  readonly boosts = signal<Boost[]>([]);
  readonly orders = signal<PaymentOrder[]>([]);
  readonly profiles = this.state.profiles;
  readonly loading = signal(false);
  readonly busy = signal(false);

  readonly selectedProfileId = signal('');
  readonly days = signal(7);
  readonly selectedPackId = signal('');
  readonly proofFile = signal<File | null>(null);
  readonly ordering = signal(false);

  ngOnInit(): void {
    void this.state.load();
    this.load();
  }

  load(): void {
    this.loading.set(true);

    this.api.balance().subscribe({
      next: (summary) => this.balance.set(summary),
      error: (error: unknown) => console.error('Error loading balance', error),
    });
    this.api.packs().subscribe({
      next: (packs) => this.packs.set(packs),
      error: (error: unknown) => console.error('Error loading packs', error),
    });
    this.api.plans().subscribe({
      next: (plans) => this.plans.set(plans),
      error: (error: unknown) => console.error('Error loading plans', error),
    });
    this.api.myBoosts().subscribe({
      next: (boosts) => {
        this.boosts.set(boosts);
        this.loading.set(false);
      },
      error: (error: unknown) => {
        console.error('Error loading boosts', error);
        this.loading.set(false);
      },
    });
    this.api.myOrders().subscribe({
      next: (orders) => this.orders.set(orders),
      error: (error: unknown) => console.error('Error loading orders', error),
    });
  }

  selectProfile(value: string): void {
    this.selectedProfileId.set(value);
  }

  buy(): void {
    const profileId = this.selectedProfileId() ? Number(this.selectedProfileId()) : null;
    if (!profileId || this.busy()) {
      this.notification.error('Select a profile first.');
      return;
    }

    this.busy.set(true);
    this.api.purchase(profileId, this.days()).subscribe({
      next: () => {
        this.busy.set(false);
        this.notification.success('Boost activated.');
        this.refreshAfterPurchase();
      },
      error: (error: unknown) => {
        this.busy.set(false);
        const message =
          (error as { error?: { message?: string } } | null)?.error?.message ??
          'Could not activate the boost.';
        console.error('Error purchasing boost', error);
        this.notification.error(message);
      },
    });
  }

  costFor(days: number): number {
    return days === 30 ? 3 : 1;
  }

  selectPack(value: string): void {
    this.selectedPackId.set(value);
  }

  onProof(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.proofFile.set(input.files?.[0] ?? null);
  }

  buyCredits(): void {
    const pack = this.selectedPackId() ? Number(this.selectedPackId()) : null;
    const file = this.proofFile();
    if (!pack || !file || this.ordering()) {
      this.notification.error('Select a pack and attach the payment proof.');
      return;
    }

    this.ordering.set(true);
    this.api.createOrder(pack, file).subscribe({
      next: () => {
        this.ordering.set(false);
        this.proofFile.set(null);
        this.notification.success('Order created. It will be reviewed by an admin.');
        this.api.myOrders().subscribe({ next: (orders) => this.orders.set(orders) });
      },
      error: (error: unknown) => {
        this.ordering.set(false);
        const message =
          (error as { error?: { message?: string } } | null)?.error?.message ??
          'Could not create the order.';
        console.error('Error creating payment order', error);
        this.notification.error(message);
      },
    });
  }

  private refreshAfterPurchase(): void {
    this.api.balance().subscribe({ next: (summary) => this.balance.set(summary) });
    this.api.myBoosts().subscribe({ next: (boosts) => this.boosts.set(boosts) });
  }
}
