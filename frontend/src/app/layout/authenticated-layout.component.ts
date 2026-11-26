import { AsyncPipe, NgIf } from '@angular/common';
import { BreakpointObserver } from '@angular/cdk/layout';
import { Component, inject } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatSidenav, MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { map, shareReplay } from 'rxjs';
import { AuthService } from '../core/auth/auth.service';

@Component({
  selector: 'app-authenticated-layout',
  standalone: true,
  imports: [
    AsyncPipe,
    NgIf,
    MatButtonModule,
    MatIconModule,
    MatListModule,
    MatSidenavModule,
    MatToolbarModule,
    RouterLink,
    RouterLinkActive,
    RouterOutlet
  ],
  template: `
    <mat-sidenav-container class="shell-container">
      <mat-sidenav #drawer class="shell-sidenav" [mode]="(isHandset$ | async) ? 'over' : 'side'"
        [opened]="!(isHandset$ | async)" role="navigation" aria-label="Main navigation">
        <mat-toolbar class="brand-toolbar">
          <mat-icon aria-hidden="true">graphic_eq</mat-icon>
          <span>DataVoice</span>
        </mat-toolbar>
        <mat-nav-list>
          <a mat-list-item routerLink="/recordings" routerLinkActive="active-link"
            ariaCurrentWhenActive="page" (click)="closeOnHandset(drawer)">
            <mat-icon matListItemIcon aria-hidden="true">headset_mic</mat-icon>
            <span matListItemTitle>Recordings</span>
          </a>
        </mat-nav-list>
        <div class="sidenav-footer">CALL RECORDING MANAGER</div>
      </mat-sidenav>

      <mat-sidenav-content class="shell-content">
        <mat-toolbar class="top-toolbar">
          <button *ngIf="isHandset$ | async" mat-icon-button class="menu-button"
            (click)="drawer.toggle()" aria-label="Toggle navigation">
            <mat-icon>menu</mat-icon>
          </button>
          <div class="toolbar-heading">
            <span class="eyebrow">DATAVOICE WORKSPACE</span>
            <span class="toolbar-title">Recording manager</span>
          </div>
          <span class="toolbar-spacer"></span>
          <div class="identity" aria-label="Signed in user">
            <span class="identity-avatar" aria-hidden="true">{{ authService.username.charAt(0).toUpperCase() }}</span>
            <span class="identity-copy">
              <span class="identity-name">{{ authService.username }}</span>
              <span class="identity-role">{{ authService.role }}</span>
            </span>
          </div>
          <button mat-button class="logout-button" (click)="authService.logout()">
            <mat-icon>logout</mat-icon>
            <span>Logout</span>
          </button>
        </mat-toolbar>

        <main class="page-content">
          <router-outlet></router-outlet>
        </main>
      </mat-sidenav-content>
    </mat-sidenav-container>
  `,
  styles: []
})
export class AuthenticatedLayoutComponent {
  private readonly breakpointObserver = inject(BreakpointObserver);
  readonly authService = inject(AuthService);
  readonly isHandset$ = this.breakpointObserver.observe('(max-width: 767px)').pipe(
    map(({ matches }) => matches),
    shareReplay({ bufferSize: 1, refCount: true })
  );

  closeOnHandset(drawer: MatSidenav): void {
    if (this.breakpointObserver.isMatched('(max-width: 767px)')) {
      drawer.close();
    }
  }
}