import { Directive, ElementRef, EventEmitter, Input, OnChanges, Output, inject } from '@angular/core';
import {
  caretPositionForDigits,
  cleanCopDigits,
  formatCopInput,
  parseCop,
} from '@shared/utils/currency-format';

/**
 * Input de montos COP: muestra separadores de miles mientras se escribe/pega
 * y emite el entero limpio (p. ej. "90.000" -> 90000; vacio -> null).
 */
@Directive({
  selector: 'input[appCurrencyInput]',
  standalone: true,
  host: {
    '(input)': 'onInput($event)',
    '(focus)': 'onFocus()',
    '(blur)': 'onBlur()',
  },
})
export class CurrencyInputDirective implements OnChanges {
  private readonly element = inject<ElementRef<HTMLInputElement>>(ElementRef);
  private focused = false;

  @Input('appCurrencyInput') value: number | string | null | undefined = null;
  @Output('appCurrencyInputChange') valueChange = new EventEmitter<number | null>();

  constructor() {
    const input = this.element.nativeElement;
    input.type = 'text';
    input.inputMode = 'numeric';
    input.autocomplete = 'off';
  }

  ngOnChanges(): void {
    this.writeFormatted();
  }

  onFocus(): void {
    this.focused = true;
  }

  onBlur(): void {
    this.focused = false;
    this.writeFormatted();
  }

  onInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    const rawValue = input.value;
    const caret = input.selectionStart ?? rawValue.length;
    const digitsBeforeCaret = cleanCopDigits(rawValue.slice(0, caret)).length;
    const digits = cleanCopDigits(rawValue);
    const formatted = formatCopInput(digits);

    if (input.value !== formatted) {
      input.value = formatted;
      const nextCaret = caretPositionForDigits(formatted, digitsBeforeCaret);
      input.setSelectionRange(nextCaret, nextCaret);
    }

    this.valueChange.emit(parseCop(digits));
  }

  private writeFormatted(): void {
    const input = this.element.nativeElement;
    const formatted = formatCopInput(this.value);
    if (this.focused && cleanCopDigits(input.value) === cleanCopDigits(formatted)) {
      return;
    }
    if (input.value !== formatted) {
      input.value = formatted;
    }
  }
}
