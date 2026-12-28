import { Observable } from 'rxjs';
import { DialogService } from '@shared/services/dialog/dialog.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { ProfileState } from '../models/admin-profile.model';
import { AdminProfilesStateService } from './admin-profiles.state.service';

export function applyProfileStatus(
  state: AdminProfilesStateService,
  notification: NotificationService,
  id: string,
  status: ProfileState,
  successMessage: string,
): void {
  state.changeStatus(id, status).subscribe({
    next: () => notification.success(successMessage),
    error: (error: unknown) => {
      console.error('Error updating profile status', error);
      notification.error('No se pudo actualizar el estado del perfil.');
    },
  });
}

export function confirmProfileDeactivation(
  dialog: DialogService,
  profileName: string,
): Observable<boolean> {
  return dialog.openConfirmation(
    '¿Desactivar perfil?',
    `"${profileName}" se ocultará del sitio público. La cuenta seguirá activa.`,
    'Desactivar',
    'Cancelar',
    'danger',
  );
}
