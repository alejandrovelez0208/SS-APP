export type AccountType = 'INDEPENDENT' | 'AGENCY' | 'MEMBER';

export interface AuthUser {
  token?: string | null;
  refreshToken?: string | null;
  email: string;
  fullName: string;
  role: 'ADMIN' | 'MODERATOR' | 'USER' | 'USERS';
  accountId?: number | null;
  profileId: number | null;
  profileComplete: boolean;
  emailVerified: boolean;
  accountType: AccountType | null;
}
