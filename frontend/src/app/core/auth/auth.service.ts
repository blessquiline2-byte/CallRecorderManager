import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';

export interface UserInfo {
  username: string;
  role: string;
  agentId: string | null;
}

@Injectable({ providedIn: 'root' })
export class AuthService {
  private router = inject(Router);
  private token: string | null = null;
  private userInfo: UserInfo | null = null;

  login(token: string, userInfo: UserInfo): void {
    this.token = token;
    this.userInfo = userInfo;
  }

  logout(): void {
    this.token = null;
    this.userInfo = null;
    this.router.navigate(['/login']);
  }

  getToken(): string | null {
    return this.token;
  }

  isAuthenticated(): boolean {
    return this.token !== null;
  }

  get username(): string {
    return this.userInfo?.username ?? '';
  }

  get role(): string {
    return this.userInfo?.role ?? '';
  }

  get agentId(): string | null {
    return this.userInfo?.agentId ?? null;
  }

  isAdmin(): boolean {
    return this.userInfo?.role === 'ADMIN';
  }
}
