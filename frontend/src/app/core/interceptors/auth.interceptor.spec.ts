import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AuthService } from '../auth/auth.service';
import { authInterceptor } from './auth.interceptor';

describe('authInterceptor', () => {
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([authInterceptor])),
        provideHttpClientTesting()
      ]
    });
  });

  afterEach(() => TestBed.inject(HttpTestingController).verify());

  it('adds the bearer token to authenticated API requests', () => {
    TestBed.inject(AuthService).login('sample-jwt', { username: 'admin', role: 'ADMIN', agentId: null });
    const httpTestingController = TestBed.inject(HttpTestingController);
    TestBed.inject(HttpClient).get('/api/recordings').subscribe();

    const request = httpTestingController.expectOne('/api/recordings');
    expect(request.request.headers.get('Authorization')).toBe('Bearer sample-jwt');
    request.flush({});
  });
});