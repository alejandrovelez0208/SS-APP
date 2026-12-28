import { Injectable } from '@angular/core';
import { MatDialog } from '@angular/material/dialog';
import { Observable } from 'rxjs';
import { ConfirmDialog } from '../../components/confirm-dialog/confirm-dialog';
import { ReasonDialog, ReasonDialogData } from '../../components/reason-dialog/reason-dialog';
import { DIALOG_CONFIG } from '../../constants/dialog.config';

@Injectable({
  providedIn: 'root',
})
export class DialogService {
  constructor(private dialog: MatDialog) {}

  openConfirmation(
    title: string,
    message: string,
    confirmText: string = 'Confirmar',
    cancelText: string = 'Cancelar',
    type: 'warning' | 'danger' | 'info' = 'warning',
  ): Observable<boolean> {
    const dialogRef = this.dialog.open(ConfirmDialog, {
      ...DIALOG_CONFIG.CONFIRM,
      data: {
        title,
        message,
        confirmText,
        cancelText,
        type,
      },
    });
    return dialogRef.afterClosed();
  }

  /**
   * Diálogo de motivo/confirmación con textarea dentro de la app (evita window.prompt).
   */
  openReason(data: ReasonDialogData): Observable<string | undefined> {
    const dialogRef = this.dialog.open(ReasonDialog, {
      width: '500px',
      maxWidth: '92vw',
      data,
      panelClass: ['custom_dialog-container', 'reason-dialog-panel'],
    });
    return dialogRef.afterClosed();
  }

  /**
   * Aviso informativo con un único botón (sin acción de cancelar).
   */
  openNotice(title: string, message: string, confirmText: string = 'Entendido'): Observable<boolean> {
    const dialogRef = this.dialog.open(ConfirmDialog, {
      ...DIALOG_CONFIG.CONFIRM,
      data: {
        title,
        message,
        confirmText,
        type: 'info',
        notice: true,
      },
    });
    return dialogRef.afterClosed();
  }
}
