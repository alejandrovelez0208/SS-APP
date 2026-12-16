import { Component, computed, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { FormDialogService } from '@shared/services/dialog/form-dialog.service';
import { NotificationService } from '@shared/services/notification/notification.service';
import { ProfileStatusChip } from '../../components/profile-status-chip/profile-status-chip';
import { ProfileStateService } from '../../data-access/profile-state.service';
import { AGENCY_MULTI_PROFILE_ENABLED } from '../../constants/feature-flags';
import { Profile, ProfileStatus } from '../../models/profile.model';

interface ProfileRow {
  profile: Profile;
  photoCount: number;
}

@Component({
  selector: 'app-panel-profiles',
  imports: [MatButtonModule, MatIconModule, ProfileStatusChip, RouterLink],
  templateUrl: './profiles.html',
  styleUrls: ['../../styles/panel-page.css', './profiles.css'],
})
export class Profiles {
  private readonly state = inject(ProfileStateService);
  private readonly formDialog = inject(FormDialogService);
  private readonly notification = inject(NotificationService);

  readonly isAgency = this.state.isAgency;
  readonly multiProfileEnabled = AGENCY_MULTI_PROFILE_ENABLED;
  readonly canAddProfile = this.state.canAddProfile;

  readonly rows = computed<ProfileRow[]>(() =>
    this.state.profiles().map((profile) => ({
      profile,
      photoCount: profile.photos.length,
    })),
  );

  readonly profileStatus = ProfileStatus;

  createProfile(): void {
    this.formDialog
      .open<{ name: string }>({
        titulo: 'Nuevo perfil',
        icono: 'add_circle',
        campos: [
          {
            tipo: 'text',
            nombre: 'name',
            etiqueta: 'Nombre del perfil',
            icono: 'badge',
          },
        ],
      })
      .subscribe((value) => {
        if (!value?.name?.trim()) {
          return;
        }
        this.state
          .addProfile(value.name.trim())
          .then(() => this.notification.success('Perfil creado.'))
          .catch((error: unknown) => {
            console.error('Error creating profile', error);
            this.notification.error('No se pudo crear el perfil.');
          });
      });
  }

  pause(row: ProfileRow): void {
    const nextStatus =
      row.profile.status === ProfileStatus.PAUSED ? ProfileStatus.ACTIVE : ProfileStatus.PAUSED;
    this.state.selectProfile(row.profile.id);
    void this.state.setStatus(nextStatus);
  }
}
