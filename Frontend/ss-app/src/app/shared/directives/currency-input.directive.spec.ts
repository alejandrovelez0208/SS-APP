import { Component, signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { CurrencyInputDirective } from './currency-input.directive';

@Component({
  imports: [CurrencyInputDirective],
  template: `
    <input
      appCurrencyInput
      [appCurrencyInput]="amount()"
      (appCurrencyInputChange)="amount.set($event)"
    />
  `,
})
class HostComponent {
  readonly amount = signal<number | null>(null);
}

describe('CurrencyInputDirective', () => {
  let fixture: ComponentFixture<HostComponent>;
  let input: HTMLInputElement;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [HostComponent],
    }).compileComponents();

    fixture = TestBed.createComponent(HostComponent);
    await fixture.whenStable();
    input = fixture.nativeElement.querySelector('input');
  });

  async function type(value: string): Promise<void> {
    input.value = value;
    input.dispatchEvent(new Event('input'));
    await fixture.whenStable();
  }

  async function setAmount(value: number | null): Promise<void> {
    fixture.componentInstance.amount.set(value);
    await fixture.whenStable();
  }

  it('starts as a text numeric input and formats the initial value', async () => {
    await setAmount(250000);

    expect(input.type).toBe('text');
    expect(input.inputMode).toBe('numeric');
    expect(input.value).toBe('250.000');
  });

  it('formats while typing digits and emits clean integer values', async () => {
    await type('90000');

    expect(input.value).toBe('90.000');
    expect(fixture.componentInstance.amount()).toBe(90000);

    await type('900001');
    expect(input.value).toBe('900.001');
    expect(fixture.componentInstance.amount()).toBe(900001);
  });

  it('handles paste with currency symbols and dots', async () => {
    await type('$ 2.500.000');

    expect(input.value).toBe('2.500.000');
    expect(fixture.componentInstance.amount()).toBe(2500000);
    expect(input.selectionStart).toBe(input.value.length);
  });

  it('emits null when the input is cleared', async () => {
    await setAmount(250000);
    await type('');

    expect(input.value).toBe('');
    expect(fixture.componentInstance.amount()).toBeNull();
  });

  it('formats an external write when not focused', async () => {
    await setAmount(69000);

    expect(input.value).toBe('69.000');
  });
});
