import { Component } from '@angular/core';
import { ChangePassword } from '@shared/components/change-password/change-password';

@Component({
  selector: 'app-admin-settings',
  imports: [ChangePassword],
  templateUrl: './settings.html',
  styleUrls: ['../../styles/admin-page.css', '../../styles/admin-material.css', './settings.css'],
})
export class AdminSettings {}
