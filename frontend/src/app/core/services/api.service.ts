import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpEvent } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  LoginRequest,
  LoginResponse,
  PaginatedResponse,
  RecordingDTO,
  RecordingDetailDTO,
  TagDTO
} from '../../shared/models';

const API_URL = 'http://localhost:8080/api';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);

  login(request: LoginRequest): Observable<LoginResponse> {
    return this.http.post<LoginResponse>(`${API_URL}/auth/login`, request);
  }

  getRecordings(params: {
    startDate?: string;
    endDate?: string;
    agentId?: string;
    caller?: string;
    callee?: string;
    page?: number;
    size?: number;
    sort?: string;
  }): Observable<PaginatedResponse<RecordingDTO>> {
    return this.http.get<PaginatedResponse<RecordingDTO>>(`${API_URL}/recordings`, { params });
  }

  getRecording(id: number): Observable<RecordingDetailDTO> {
    return this.http.get<RecordingDetailDTO>(`${API_URL}/recordings/${id}`);
  }

  addTag(recordingId: number, name: string): Observable<TagDTO[]> {
    return this.http.post<TagDTO[]>(`${API_URL}/recordings/${recordingId}/tags`, { name });
  }

  removeTag(recordingId: number, tagId: number): Observable<TagDTO[]> {
    return this.http.delete<TagDTO[]>(`${API_URL}/recordings/${recordingId}/tags/${tagId}`);
  }

  uploadMedia(recordingId: number, file: File): Observable<HttpEvent<void>> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<void>(`${API_URL}/recordings/${recordingId}/media`, formData, {
      reportProgress: true,
      observe: 'events'
    });
  }

  getMedia(recordingId: number): Observable<Blob> {
    return this.http.get(`${API_URL}/recordings/${recordingId}/media`, { responseType: 'blob' });
  }
}
