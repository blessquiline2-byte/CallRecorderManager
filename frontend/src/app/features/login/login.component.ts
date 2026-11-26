import { Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { AuthService } from '../../core/auth/auth.service';
import { ApiService } from '../../core/services/api.service';
import { LoginResponse } from '../../shared/models';
import { NgIf } from '@angular/common';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, MatFormFieldModule, MatInputModule, MatButtonModule, NgIf],
  template: `
    <div class="login-page">
      <div class="ambient-glow ambient-glow--top" aria-hidden="true"></div>
      <div class="ambient-glow ambient-glow--bottom" aria-hidden="true"></div>

      <header class="brand-bar">
        <div class="brand-lockup" aria-label="DataVoice Recording Manager">
          <span class="brand-mark" aria-hidden="true"><i></i><i></i><i></i><i></i></span>
          <span class="brand-name">DataVoice</span>
          <span class="brand-divider" aria-hidden="true"></span>
          <span class="brand-product">RECORDING MANAGER</span>
        </div>
        <span class="access-label"><span class="access-dot"></span> Secure workspace</span>
      </header>

      <main class="login-layout">
        <section class="welcome-panel" aria-labelledby="welcome-title">
          <div class="eyebrow"><span class="eyebrow-line"></span> RECORDING OPERATIONS</div>
          <h1 id="welcome-title">Every conversation,<br><span>clearly accounted for.</span></h1>
          <p class="welcome-copy">A dependable workspace for the recordings and details your team needs to stay informed, connected, and confident.</p>

          <div class="benefit-list" aria-label="Workspace benefits">
            <div class="benefit-item">
              <span class="benefit-number">01</span>
              <div><strong>Reliable access</strong><span>Your recordings, protected by role-based sign in.</span></div>
            </div>
            <div class="benefit-item">
              <span class="benefit-number">02</span>
              <div><strong>Clear context</strong><span>Find the details and locations behind each call.</span></div>
            </div>
          </div>

          <div class="signal-visual" aria-hidden="true">
            <div class="signal-orbit signal-orbit--outer"></div>
            <div class="signal-orbit signal-orbit--inner"></div>
            <div class="signal-core"><span class="brand-mark"><i></i><i></i><i></i><i></i></span></div>
            <div class="signal-wave"><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i><i></i></div>
            <span class="signal-caption">BUILT FOR CLARITY</span>
          </div>
        </section>

        <section class="auth-panel" aria-labelledby="login-title">
          <div class="login-card">
            <div class="card-kicker"><span></span> ACCOUNT ACCESS</div>
            <h2 id="login-title">Welcome back</h2>
            <p class="card-description">Sign in to continue to your recording workspace.</p>

            <form [formGroup]="loginForm" (ngSubmit)="onLogin()">
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Username</mat-label>
                <input matInput formControlName="username" type="text" autocomplete="username" aria-label="Username">
              </mat-form-field>
              <mat-form-field appearance="outline" class="full-width">
                <mat-label>Password</mat-label>
                <input matInput formControlName="password" type="password" autocomplete="current-password" aria-label="Password">
              </mat-form-field>
              <div *ngIf="error" class="error-message" role="alert" aria-live="assertive">{{ error }}</div>
              <button mat-flat-button color="primary" class="submit-button" type="submit" [disabled]="loginForm.invalid || loading">
                <span>{{ loading ? 'Signing in…' : 'Sign in securely' }}</span>
                <span class="button-arrow" aria-hidden="true">→</span>
              </button>
            </form>

            <div class="security-note"><span class="security-icon" aria-hidden="true">✓</span> Authorized DataVoice users only</div>
          </div>
          <p class="support-note">Need access? Contact your system administrator.</p>
        </section>
      </main>

      <footer class="page-footer">
        <span>DATAVOICE <span class="footer-separator">/</span> RECORDING MANAGER</span>
        <span>Secure access for your team</span>
      </footer>
    </div>
  `
})
export class LoginComponent {
  private fb = inject(FormBuilder);
  private authService = inject(AuthService);
  private apiService = inject(ApiService);
  private router = inject(Router);

  loginForm: FormGroup = this.fb.group({
    username: ['', [Validators.required]],
    password: ['', [Validators.required]]
  });

  error = '';
  loading = false;

  onLogin(): void {
    if (this.loginForm.invalid) return;
    this.loading = true;
    this.error = '';

    this.apiService.login(this.loginForm.value).subscribe({
      next: (response: LoginResponse) => {
        this.authService.login(response.token, {
          username: response.username,
          role: response.role,
          agentId: response.agentId
        });
        this.router.navigate(['/recordings']);
      },
      error: () => {
        this.error = 'Invalid username or password';
        this.loading = false;
      }
    });
  }
}
