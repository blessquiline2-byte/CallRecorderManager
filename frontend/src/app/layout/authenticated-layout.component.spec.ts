import { TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideRouter, Router } from '@angular/router';
import { AuthService } from '../core/auth/auth.service';
import { AuthenticatedLayoutComponent } from './authenticated-layout.component';

describe('AuthenticatedLayoutComponent', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AuthenticatedLayoutComponent],
      providers: [provideRouter([]), provideNoopAnimations()]
    }).compileComponents();
  });

  it('renders the navigation, user identity, and logout control inside the protected shell', async () => {
    const authService = TestBed.inject(AuthService);
    authService.login('token', { username: 'admin', role: 'ADMIN', agentId: null });
    const fixture = TestBed.createComponent(AuthenticatedLayoutComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('mat-sidenav')).toBeTruthy();
    expect(fixture.nativeElement.textContent).toContain('Recordings');
    expect(fixture.nativeElement.textContent).toContain('admin');
    expect(fixture.nativeElement.textContent).toContain('ADMIN');
    expect(fixture.nativeElement.querySelector('.logout-button')).toBeTruthy();
  });

  it('clears authentication and navigates to login on logout', () => {
    const authService = TestBed.inject(AuthService);
    authService.login('token', { username: 'admin', role: 'ADMIN', agentId: null });
    const router = TestBed.inject(Router);
    spyOn(router, 'navigate').and.returnValue(Promise.resolve(true));
    const fixture = TestBed.createComponent(AuthenticatedLayoutComponent);
    fixture.detectChanges();

    fixture.nativeElement.querySelector('.logout-button').click();

    expect(authService.isAuthenticated()).toBeFalse();
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
  });
});