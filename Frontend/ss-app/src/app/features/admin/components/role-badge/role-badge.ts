import { Component, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { AccountRole } from '../../models/admin-account.model';

@Component({
  selector: 'app-role-badge',
  imports: [MatIconModule],
  template: `
    <span class="role-badge" [class.admin]="role() === 'ADMIN'" [class.moderator]="role() === 'MODERATOR'">
      <mat-icon aria-hidden="true">
        {{ role() === 'ADMIN' ? 'admin_panel_settings' : role() === 'MODERATOR' ? 'shield_person' : 'person' }}
      </mat-icon>
      {{ role() === 'ADMIN' ? 'Admin' : role() === 'MODERATOR' ? 'Moderator' : 'User' }}
    </span>
  `,
  styleUrl: './role-badge.css',
})
export class RoleBadge {
  readonly role = input.required<AccountRole>();
}
