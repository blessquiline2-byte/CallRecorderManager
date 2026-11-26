import { TestBed } from '@angular/core/testing';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { provideRouter } from '@angular/router';
import { of, Subject, throwError } from 'rxjs';
import { AuthService } from '../../core/auth/auth.service';
import { ApiService } from '../../core/services/api.service';
import { PaginatedResponse, RecordingDTO } from '../../shared/models';
import { RecordingsComponent } from './recordings.component';

const emptyResponse: PaginatedResponse<RecordingDTO> = {
  content: [],
  page: 0,
  size: 20,
  totalElements: 0,
  totalPages: 0
};

describe('RecordingsComponent', () => {
  let apiService: jasmine.SpyObj<ApiService>;

  beforeEach(async () => {
    apiService = jasmine.createSpyObj<ApiService>('ApiService', ['getRecordings']);
    apiService.getRecordings.and.returnValue(of(emptyResponse));
    await TestBed.configureTestingModule({
      imports: [RecordingsComponent],
      providers: [
        provideRouter([]),
        provideNoopAnimations(),
        { provide: ApiService, useValue: apiService }
      ]
    }).compileComponents();
  });

  it('shows the agent filter to ADMIN users only', () => {
    TestBed.inject(AuthService).login('token', { username: 'admin', role: 'ADMIN', agentId: null });
    const fixture = TestBed.createComponent(RecordingsComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[data-testid="agent-filter"]')).toBeTruthy();
  });

  it('keeps search actions aligned in the compact filter grid', () => {
    TestBed.inject(AuthService).login('token', { username: 'admin', role: 'ADMIN', agentId: null });
    const fixture = TestBed.createComponent(RecordingsComponent);
    fixture.detectChanges();
    const filters = fixture.nativeElement.querySelector('.search-filters') as HTMLElement;

    expect(filters.querySelectorAll('mat-form-field').length).toBe(3);
    expect(filters.querySelector('.filter-actions')).toBeTruthy();
    expect(filters.querySelector('.filter-actions button[mat-flat-button]')?.textContent).toContain('Search');
  });

  it('provides separate native date and time pickers for both range bounds', () => {
    const fixture = TestBed.createComponent(RecordingsComponent);
    fixture.detectChanges();
    const filters = fixture.nativeElement.querySelector('.search-filters') as HTMLElement;

    expect(filters.querySelectorAll('input[type="date"]').length).toBe(2);
    expect(filters.querySelectorAll('input[type="time"]').length).toBe(2);
  });

  it('uses server-owned agent filtering for AGENT users and does not send an agent override', () => {
    TestBed.inject(AuthService).login('token', { username: 'agent1', role: 'AGENT', agentId: 'a-42' });
    const fixture = TestBed.createComponent(RecordingsComponent);
    fixture.detectChanges();
    apiService.getRecordings.calls.reset();
    fixture.componentInstance.filters.agentId = 'agent-other';

    fixture.componentInstance.search();

    expect(fixture.nativeElement.querySelector('[data-testid="agent-filter"]')).toBeNull();
    expect(apiService.getRecordings).toHaveBeenCalledWith({ page: 0, size: 20, sort: 'startTime,desc' });
  });

  it('passes date, agent, caller, and callee filters with normalized timestamps', () => {
    TestBed.inject(AuthService).login('token', { username: 'admin', role: 'ADMIN', agentId: null });
    const fixture = TestBed.createComponent(RecordingsComponent);
    fixture.detectChanges();
    apiService.getRecordings.calls.reset();
    const startDate = '2026-11-13';
    const startTime = '08:21';
    const endDate = '2026-11-13';
    const endTime = '08:29';
    fixture.componentInstance.filters = {
      startDate,
      startTime,
      endDate,
      endTime,
      agentId: ' a-42 ',
      caller: ' +12025550123 ',
      callee: ' +12025559876 '
    };

    fixture.componentInstance.search();

    expect(apiService.getRecordings).toHaveBeenCalledWith({
      page: 0,
      size: 20,
      sort: 'startTime,desc',
      startDate: new Date(`${startDate}T${startTime}`).toISOString(),
      endDate: new Date(`${endDate}T${endTime}`).toISOString(),
      agentId: 'a-42',
      caller: '+12025550123',
      callee: '+12025559876'
    });
  });

  it('uses the full selected dates when no times are specified', () => {
    const fixture = TestBed.createComponent(RecordingsComponent);
    fixture.detectChanges();
    apiService.getRecordings.calls.reset();
    fixture.componentInstance.filters.startDate = '2026-11-13';
    fixture.componentInstance.filters.endDate = '2026-11-14';

    fixture.componentInstance.search();

    expect(apiService.getRecordings).toHaveBeenCalledWith(jasmine.objectContaining({
      startDate: new Date('2026-11-13T00:00:00').toISOString(),
      endDate: new Date('2026-11-14T23:59:59.999').toISOString()
    }));
  });

  it('loads the selected page and page size from the paginator', () => {
    const fixture = TestBed.createComponent(RecordingsComponent);
    fixture.detectChanges();
    apiService.getRecordings.calls.reset();

    fixture.componentInstance.onPageChange({ pageIndex: 2, pageSize: 10, length: 31 });

    expect(apiService.getRecordings).toHaveBeenCalledWith({ page: 2, size: 10, sort: 'startTime,desc' });
  });

  it('shows loading and empty states and reports API failures', () => {
    const response = new Subject<PaginatedResponse<RecordingDTO>>();
    apiService.getRecordings.and.returnValue(response.asObservable());
    const fixture = TestBed.createComponent(RecordingsComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Loading recordings');
    response.next(emptyResponse);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('No recordings found');

    apiService.getRecordings.and.returnValue(throwError(() => new Error('network error')));
    fixture.componentInstance.loadRecordings();
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="alert"]')).toBeTruthy();
    expect(fixture.nativeElement.textContent).toContain('Unable to load recordings');
  });

  it('rejects invalid date ranges before issuing a search request', () => {
    const fixture = TestBed.createComponent(RecordingsComponent);
    fixture.detectChanges();
    apiService.getRecordings.calls.reset();
    fixture.componentInstance.filters.startDate = 'invalid-date';

    fixture.componentInstance.search();

    expect(apiService.getRecordings).not.toHaveBeenCalled();
    expect(fixture.componentInstance.error).toContain('valid date');
  });

  it('rejects a time-only filter without a date', () => {
    const fixture = TestBed.createComponent(RecordingsComponent);
    fixture.detectChanges();
    apiService.getRecordings.calls.reset();
    fixture.componentInstance.filters.startTime = '08:21';

    fixture.componentInstance.search();

    expect(apiService.getRecordings).not.toHaveBeenCalled();
    expect(fixture.componentInstance.error).toContain('valid date');
  });
});