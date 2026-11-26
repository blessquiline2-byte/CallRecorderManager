import { authGuard } from './core/guards/auth.guard';
import { routes } from './app.routes';

describe('application routes', () => {
  it('keeps login public and outside the authenticated layout', () => {
    const loginRoute = routes.find(route => route.path === 'login');

    expect(loginRoute?.loadComponent).toBeDefined();
    expect(loginRoute?.canActivate).toBeUndefined();
    expect(loginRoute?.children).toBeUndefined();
  });

  it('places recording pages under an authenticated parent and child guard', () => {
    const authenticatedRoute = routes.find(route => route.path === '');

    expect(authenticatedRoute?.canActivate).toEqual([authGuard]);
    expect(authenticatedRoute?.canActivateChild).toEqual([authGuard]);
    expect(authenticatedRoute?.children?.map(route => route.path)).toContain('recordings');
    expect(authenticatedRoute?.children?.map(route => route.path)).toContain('recordings/:id');
  });
});