import { Component, Inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MAT_DIALOG_DATA, MatDialogModule, MatDialogRef } from '@angular/material/dialog';

export interface ReasonDialogData {
  title: string;
  message?: string;
  label?: string;
  placeholder?: string;
  required?: boolean;
  confirmText?: string;
  initialValue?: string;
}

@Component({
  selector: 'app-reason-dialog',
  imports: [FormsModule, MatButtonModule, MatIconModule, MatDialogModule],
  template: `
    <div class="reason-dialog">
      <div class="reason-head">
        <mat-icon>warning_amber</mat-icon>
        <h2 mat-dialog-title>{{ data.title }}</h2>
      </div>
      @if (data.message) {
        <p class="reason-message">{{ data.message }}</p>
      }
      <label class="reason-label" for="reason-input">{{ data.label || 'Motivo' }}</label>
      <textarea
        id="reason-input"
        rows="4"
        maxlength="500"
        [placeholder]="data.placeholder || ''"
        [(ngModel)]="value"
        (ngModelChange)="touched = true"
      ></textarea>
      @if (error) {
        <p class="reason-error">{{ error }}</p>
      }
      <div class="reason-actions">
        <button type="button" mat-stroked-button class="cancel-btn" (click)="cancel()">Cancelar</button>
        <button type="button" mat-flat-button class="confirm" (click)="confirm()">
          {{ data.confirmText || 'Confirmar' }}
        </button>
      </div>
    </div>
  `,
})
export class ReasonDialog {
  value = '';
  touched = false;
  error = '';

  constructor(
    private readonly ref: MatDialogRef<ReasonDialog, string | undefined>,
    @Inject(MAT_DIALOG_DATA) readonly data: ReasonDialogData,
  ) {
    this.value = data.initialValue ?? '';
  }

  cancel(): void {
    this.ref.close(undefined);
  }

  confirm(): void {
    const trimmed = this.value.trim();
    if (this.data.required && !trimmed) {
      this.touched = true;
      this.error = 'Este campo es obligatorio.';
      return;
    }
    this.ref.close(trimmed);
  }
}
