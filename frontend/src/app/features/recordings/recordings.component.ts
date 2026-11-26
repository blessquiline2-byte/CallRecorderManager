import { Component, OnInit, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';
import { MatPaginatorModule, PageEvent } from '@angular/material/paginator';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatChipsModule } from '@angular/material/chips';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { AuthService } from '../../core/auth/auth.service';
import { ApiService } from '../../core/services/api.service';
import { RecordingDTO, PaginatedResponse } from '../../shared/models';

const COLUMNS = ['sessionId', 'agentId', 'caller', 'callee', 'startTime', 'status', 'media', 'actions'];

@Component({
  selector: 'app-recordings',
  standalone: true,
  imports: [CommonModule, FormsModule, MatCardModule, MatTableModule, MatPaginatorModule, MatFormFieldModule,
    MatInputModule, MatButtonModule, MatIconModule, MatChipsModule, MatProgressSpinnerModule, RouterLink],
  template: `
    <div class="recordings-page">
      <header class="page-heading">
        <div>
          <span class="eyebrow">CALL MANAGEMENT</span>
          <h1>Call recordings</h1>
          <p>Search and review recordings from your organization.</p>
        </div>
        <div class="recording-count"><mat-icon>headset_mic</mat-icon>{{ totalElements }} recordings</div>
      </header>

      <mat-card class="search-card" appearance="outlined">
        <mat-card-header>
          <mat-card-title>Find a recording</mat-card-title>
          <mat-card-subtitle>Filter by call details, date, and time.</mat-card-subtitle>
        </mat-card-header>
        <mat-card-content class="search-content">
          <div class="search-filters">
            <div class="date-time-filter">
              <span class="date-time-label">From</span>
              <div class="date-time-controls">
                <label class="picker-control" for="recording-start-date">
                  <span>Date</span>
                  <input id="recording-start-date" type="date" [(ngModel)]="filters.startDate" aria-label="Start date">
                </label>
                <label class="picker-control" for="recording-start-time">
                  <span>Time</span>
                  <input id="recording-start-time" type="time" step="60" [(ngModel)]="filters.startTime" aria-label="Start time">
                </label>
              </div>
            </div>
            <div class="date-time-filter">
              <span class="date-time-label">To</span>
              <div class="date-time-controls">
                <label class="picker-control" for="recording-end-date">
                  <span>Date</span>
                  <input id="recording-end-date" type="date" [(ngModel)]="filters.endDate" aria-label="End date">
                </label>
                <label class="picker-control" for="recording-end-time">
                  <span>Time</span>
                  <input id="recording-end-time" type="time" step="60" [(ngModel)]="filters.endTime" aria-label="End time">
                </label>
              </div>
            </div>
            <mat-form-field *ngIf="authService.isAdmin()" appearance="outline" data-testid="agent-filter">
              <mat-label>Agent ID</mat-label>
              <input matInput [(ngModel)]="filters.agentId" placeholder="Filter by agent" aria-label="Agent ID">
            </mat-form-field>
            <mat-form-field appearance="outline">
              <mat-label>Caller</mat-label>
              <input matInput [(ngModel)]="filters.caller" placeholder="Search caller" aria-label="Caller">
            </mat-form-field>
            <mat-form-field appearance="outline">
              <mat-label>Callee</mat-label>
              <input matInput [(ngModel)]="filters.callee" placeholder="Search callee" aria-label="Callee">
            </mat-form-field>
            <div class="filter-actions">
              <button mat-flat-button color="primary" (click)="search()" [disabled]="loading">
                <mat-icon>search</mat-icon>Search
              </button>
              <button mat-button (click)="reset()" [disabled]="loading">Reset filters</button>
            </div>
          </div>
        </mat-card-content>
      </mat-card>

      <div *ngIf="error" class="error-state" role="alert">
        <mat-icon>error_outline</mat-icon>
        <span>{{ error }}</span>
        <button mat-button color="primary" (click)="loadRecordings()">Try again</button>
      </div>

      <div *ngIf="loading" class="loading-state" role="status" aria-live="polite">
        <mat-spinner diameter="32"></mat-spinner>
        <span>Loading recordings…</span>
      </div>

      <section *ngIf="!loading && !error && recordings.length === 0" class="empty-state">
        <span class="empty-icon"><mat-icon>search_off</mat-icon></span>
        <h2>No recordings found</h2>
        <p>Try adjusting your filters or date range.</p>
        <button mat-button color="primary" (click)="reset()">Clear filters</button>
      </section>

      <mat-card *ngIf="!loading && !error && recordings.length > 0" class="table-card" appearance="outlined">
        <div class="table-heading">
          <div>
            <h2>Search results</h2>
            <span>{{ totalElements }} matching recordings</span>
          </div>
          <mat-icon aria-hidden="true">tune</mat-icon>
        </div>
        <div class="table-scroll">
        <table mat-table [dataSource]="recordings" class="full-width">
          <ng-container matColumnDef="sessionId">
            <th mat-header-cell *matHeaderCellDef>Session ID</th>
            <td mat-cell *matCellDef="let r">{{ r.sessionId }}</td>
          </ng-container>
          <ng-container matColumnDef="agentId">
            <th mat-header-cell *matHeaderCellDef>Agent ID</th>
            <td mat-cell *matCellDef="let r">{{ r.agentId }}</td>
          </ng-container>
          <ng-container matColumnDef="caller">
            <th mat-header-cell *matHeaderCellDef>Caller</th>
            <td mat-cell *matCellDef="let r">{{ r.caller }}</td>
          </ng-container>
          <ng-container matColumnDef="callee">
            <th mat-header-cell *matHeaderCellDef>Callee</th>
            <td mat-cell *matCellDef="let r">{{ r.callee }}</td>
          </ng-container>
          <ng-container matColumnDef="startTime">
            <th mat-header-cell *matHeaderCellDef>Start Time</th>
            <td mat-cell *matCellDef="let r">{{ r.startTime | date:'medium' }}</td>
          </ng-container>
          <ng-container matColumnDef="status">
            <th mat-header-cell *matHeaderCellDef>Status</th>
            <td mat-cell *matCellDef="let r">
              <mat-chip [color]="getStatusColor(r.status)">{{ r.status.replace('_', ' ') }}</mat-chip>
            </td>
          </ng-container>
          <ng-container matColumnDef="media">
            <th mat-header-cell *matHeaderCellDef>Media</th>
            <td mat-cell *matCellDef="let r">
              <mat-icon *ngIf="r.mediaAvailable" class="success" aria-label="Audio available">check_circle</mat-icon>
              <mat-icon *ngIf="!r.mediaAvailable" class="warning" aria-label="No audio available">remove_circle_outline</mat-icon>
            </td>
          </ng-container>
          <ng-container matColumnDef="actions">
            <th mat-header-cell *matHeaderCellDef>Actions</th>
            <td mat-cell *matCellDef="let r">
              <button mat-icon-button color="primary" [routerLink]="['/recordings', r.id]"
                [attr.aria-label]="'View recording ' + r.sessionId">
                <mat-icon>visibility</mat-icon>
              </button>
            </td>
          </ng-container>
          <tr mat-header-row *matHeaderRowDef="COLUMNS"></tr>
          <tr mat-row *matRowDef="let row; columns: COLUMNS;"></tr>
        </table>
        </div>
        <mat-paginator [length]="totalElements" [pageSize]="pageSize" [pageIndex]="page"
          [pageSizeOptions]="[10, 20, 50]" showFirstLastButtons
          (page)="onPageChange($event)"></mat-paginator>
      </mat-card>
    </div>
  `,
  styles: []
})
export class RecordingsComponent implements OnInit {
  readonly authService = inject(AuthService);
  private readonly apiService = inject(ApiService);

  recordings: RecordingDTO[] = [];
  page = 0;
  pageSize = 20;
  totalElements = 0;
  loading = false;
  error = '';

  filters = {
    startDate: '',
    startTime: '',
    endDate: '',
    endTime: '',
    agentId: '',
    caller: '',
    callee: ''
  };

  readonly COLUMNS = COLUMNS;

  ngOnInit(): void {
    this.loadRecordings();
  }

  search(): void {
    this.page = 0;
    this.loadRecordings();
  }

  reset(): void {
    this.filters = { startDate: '', startTime: '', endDate: '', endTime: '', agentId: '', caller: '', callee: '' };
    this.page = 0;
    this.loadRecordings();
  }

  onPageChange(event: PageEvent): void {
    this.page = event.pageIndex;
    this.pageSize = event.pageSize;
    this.loadRecordings();
  }

  getStatusColor(status: string): 'primary' | 'accent' | 'warn' {
    if (status === 'COMPLETED') return 'primary';
    if (status === 'IN_PROGRESS') return 'accent';
    return 'warn';
  }

  loadRecordings(): void {
    const startDate = this.toIsoTimestamp(this.filters.startDate, this.filters.startTime, false);
    const endDate = this.toIsoTimestamp(this.filters.endDate, this.filters.endTime, true);
    const hasStartFilter = !!this.filters.startDate || !!this.filters.startTime;
    const hasEndFilter = !!this.filters.endDate || !!this.filters.endTime;
    if ((hasStartFilter && !startDate) || (hasEndFilter && !endDate)) {
      this.loading = false;
      this.error = 'Choose a valid date for each selected time.';
      return;
    }
    if (startDate && endDate && startDate > endDate) {
      this.loading = false;
      this.error = 'The start date and time must be before or equal to the end date and time.';
      return;
    }

    const params: {
      startDate?: string;
      endDate?: string;
      agentId?: string;
      caller?: string;
      callee?: string;
      page: number;
      size: number;
      sort: string;
    } = { page: this.page, size: this.pageSize, sort: 'startTime,desc' };
    if (startDate) params.startDate = startDate;
    if (endDate) params.endDate = endDate;
    if (this.authService.isAdmin() && this.filters.agentId.trim()) {
      params.agentId = this.filters.agentId.trim();
    }
    if (this.filters.caller.trim()) params.caller = this.filters.caller.trim();
    if (this.filters.callee.trim()) params.callee = this.filters.callee.trim();

    this.loading = true;
    this.error = '';
    this.apiService.getRecordings(params).subscribe({
      next: (response: PaginatedResponse<RecordingDTO>) => {
        this.recordings = response.content;
        this.totalElements = response.totalElements;
        this.loading = false;
      },
      error: () => {
        this.error = 'Unable to load recordings. Check your connection and try again.';
        this.loading = false;
      }
    });
  }

  private toIsoTimestamp(dateValue: string, timeValue: string, endOfDay: boolean): string | null {
    if (!dateValue) return null;
    if (!/^\d{4}-\d{2}-\d{2}$/.test(dateValue) || (timeValue && !/^(?:[01]\d|2[0-3]):[0-5]\d$/.test(timeValue))) {
      return null;
    }

    const [year, month, day] = dateValue.split('-').map(Number);
    const [hour, minute] = (timeValue || (endOfDay ? '23:59' : '00:00')).split(':').map(Number);
    const second = !timeValue && endOfDay ? 59 : 0;
    const millisecond = !timeValue && endOfDay ? 999 : 0;
    const timestamp = new Date(year, month - 1, day, hour, minute, second, millisecond);
    if (timestamp.getFullYear() !== year || timestamp.getMonth() !== month - 1 || timestamp.getDate() !== day) {
      return null;
    }
    return timestamp.toISOString();
  }
}
