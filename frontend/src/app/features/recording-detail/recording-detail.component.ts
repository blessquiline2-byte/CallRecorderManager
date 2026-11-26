import { Component, DestroyRef, ElementRef, inject, OnDestroy, OnInit, ViewChild } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { CommonModule } from '@angular/common';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatChipsModule } from '@angular/material/chips';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressSpinnerModule } from '@angular/material/progress-spinner';
import { FormsModule } from '@angular/forms';
import { HttpEventType } from '@angular/common/http';
import { catchError, distinctUntilChanged, map, of, Subscription, switchMap, tap } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import Feature from 'ol/Feature';
import OlMap from 'ol/Map';
import View from 'ol/View';
import Point from 'ol/geom/Point';
import TileLayer from 'ol/layer/Tile';
import VectorLayer from 'ol/layer/Vector';
import { fromLonLat } from 'ol/proj';
import OSM from 'ol/source/OSM';
import VectorSource from 'ol/source/Vector';
import { Circle as CircleStyle, Fill, Stroke, Style, Text } from 'ol/style';
import { AuthService } from '../../core/auth/auth.service';
import { ApiService } from '../../core/services/api.service';
import { RecordingDetailDTO, TagDTO } from '../../shared/models';

@Component({
  selector: 'app-recording-detail',
  standalone: true,
  imports: [CommonModule, FormsModule, MatCardModule, MatButtonModule, MatIconModule, MatChipsModule,
    MatFormFieldModule, MatInputModule, MatProgressSpinnerModule, RouterLink],
  template: `
    <div class="detail-page">
      <header class="detail-header">
        <button mat-button color="primary" routerLink="/recordings" aria-label="Back to recordings">
          <mat-icon>arrow_back</mat-icon><span>Recordings</span>
        </button>
        <div class="header-copy">
          <span class="eyebrow">RECORDING DETAILS</span>
          <h1>{{ recording?.sessionId || 'Recording' }}</h1>
        </div>
      </header>

      <div *ngIf="loading" class="loading-state" role="status" aria-live="polite">
        <mat-spinner diameter="34"></mat-spinner><span>Loading recording details…</span>
      </div>
      <section *ngIf="error" class="error-state" role="alert">
        <mat-icon>error_outline</mat-icon><span>{{ error }}</span>
        <button mat-button color="primary" (click)="reload()">Try again</button>
      </section>

      <ng-container *ngIf="recording as current">
        <div class="detail-grid">
          <mat-card class="metadata-card" appearance="outlined">
            <mat-card-header>
              <mat-card-title>Call information</mat-card-title>
              <mat-card-subtitle>Key details for this recording</mat-card-subtitle>
            </mat-card-header>
            <mat-card-content class="metadata-grid">
              <div class="metadata-item"><span>SESSION ID</span><strong>{{ current.sessionId }}</strong></div>
              <div class="metadata-item"><span>AGENT</span><strong>{{ current.agentId }}</strong></div>
              <div class="metadata-item"><span>CALLER</span><strong>{{ current.caller }}</strong></div>
              <div class="metadata-item"><span>CALLEE</span><strong>{{ current.callee }}</strong></div>
              <div class="metadata-item"><span>STARTED</span><strong>{{ current.startTime ? (current.startTime | date:'medium') : 'Not recorded' }}</strong></div>
              <div class="metadata-item"><span>ENDED</span><strong>{{ current.endTime ? (current.endTime | date:'medium') : 'Not recorded' }}</strong></div>
              <div class="metadata-item"><span>DURATION</span><strong>{{ current.duration !== null ? (current.duration + ' sec') : 'Not available' }}</strong></div>
              <div class="metadata-item"><span>STATUS</span>
                <mat-chip [color]="current.status === 'COMPLETED' ? 'primary' : 'accent'">
                  {{ current.status.replace('_', ' ') }}
                </mat-chip>
              </div>
            </mat-card-content>
          </mat-card>

          <mat-card class="media-card" appearance="outlined">
            <mat-card-header>
              <mat-card-title>Audio playback</mat-card-title>
              <mat-card-subtitle>Upload or replace audio, then listen to the saved recording</mat-card-subtitle>
            </mat-card-header>
            <mat-card-content>
              <div *ngIf="!current.mediaAvailable" class="inline-empty">
                <mat-icon>music_off</mat-icon><span>No audio file is attached to this recording.</span>
              </div>
              <div class="media-upload">
                <label for="recording-audio-file">Choose an audio file</label>
                <input #audioFileInput id="recording-audio-file" type="file" accept=".mp3,.wav,.m4a,.ogg"
                  aria-describedby="audio-upload-help" [disabled]="uploading"
                  (change)="onAudioFileSelected($event)">
                <p id="audio-upload-help" class="upload-help">MP3, WAV, M4A, or OGG; maximum file size 50 MB.
                  Uploading a new file replaces the current audio.</p>
                <div *ngIf="selectedAudioFile" class="selected-file">Selected: {{ selectedAudioFile.name }}</div>
                <button mat-flat-button color="primary" type="button" class="upload-audio-button"
                  (click)="uploadSelectedMedia()" [disabled]="!selectedAudioFile || uploading">
                  <mat-icon>upload_file</mat-icon>Upload audio
                </button>
                <div *ngIf="uploading" class="upload-progress" role="status" aria-live="polite">
                  <mat-spinner diameter="20"></mat-spinner>
                  <span>Uploading audio<span *ngIf="uploadProgress !== null">: {{ uploadProgress }}%</span>…</span>
                </div>
                <p *ngIf="uploadSuccess" class="upload-success" role="status">{{ uploadSuccess }}</p>
                <p *ngIf="uploadError" class="inline-error" role="alert">{{ uploadError }}</p>
              </div>
              <div *ngIf="current.mediaAvailable && mediaLoading" class="media-loading" role="status">
                <mat-spinner diameter="26"></mat-spinner><span>Loading audio…</span>
              </div>
              <div *ngIf="mediaError" class="inline-error" role="alert">
                <span>{{ mediaError }}</span>
                <button mat-button color="primary" (click)="retryMedia()">Retry</button>
              </div>
              <section *ngIf="audioUrl && !mediaError" class="audio-waveform" [class.is-playing]="isPlaying"
                [class.has-live-signal]="hasLiveSignal" aria-label="Audio playback">
                <div class="waveform-heading"><span class="waveform-dot"></span><span>SECURE AUDIO SIGNAL</span>
                  <span class="waveform-state">{{ isPlaying ? 'LIVE' : 'STANDBY' }}</span>
                </div>
                <div class="waveform-bars" role="img"
                  [attr.aria-label]="isPlaying ? 'Live audio waveform' : 'Audio waveform ready to play'">
                  <span *ngFor="let height of waveformBars" [style.height.px]="height"></span>
                </div>
                <div class="playback-controls">
                  <button mat-icon-button type="button" class="playback-toggle" (click)="togglePlayback()"
                    [attr.aria-label]="isPlaying ? 'Pause recording' : 'Play recording'">
                    <mat-icon>{{ isPlaying ? 'pause' : 'play_arrow' }}</mat-icon>
                  </button>
                  <div class="playback-timeline">
                    <div class="playback-time-labels"><span>{{ formatAudioTime(currentTime) }}</span>
                      <span>{{ audioDuration > 0 ? formatAudioTime(audioDuration) : '--:--' }}</span></div>
                    <input class="seek-control" type="range" min="0" [max]="audioDuration || 0"
                      [value]="currentTime" [disabled]="audioDuration <= 0"
                      aria-label="Seek through recording" (input)="seekAudio($event)">
                  </div>
                  <span class="signal-mode">{{ isPlaying && hasLiveSignal ? 'SIGNAL ACTIVE' : (isPlaying ? 'LIVE FALLBACK' : 'AUDIO READY') }}</span>
                </div>
                <div class="waveform-footer"><span>DATAVOICE / REC {{ recordingId }}</span><span>LOCAL PLAYBACK</span></div>
              </section>
              <audio #audioPlayer *ngIf="audioUrl && !mediaError" class="audio-source" [src]="audioUrl"
                preload="metadata" aria-label="Audio source for recording playback" aria-hidden="true" tabindex="-1"
                (play)="onAudioPlay(audioPlayer)" (pause)="onAudioPause()" (ended)="onAudioEnded(audioPlayer)"
                (loadedmetadata)="onAudioMetadata(audioPlayer)" (timeupdate)="onAudioTimeUpdate(audioPlayer)"
                (error)="onAudioError()"></audio>
            </mat-card-content>
          </mat-card>

          <mat-card class="locations-card" appearance="outlined">
            <mat-card-header>
              <mat-card-title>Call locations</mat-card-title>
              <mat-card-subtitle>Event coordinates and timestamps</mat-card-subtitle>
            </mat-card-header>
            <mat-card-content>
              <ng-container *ngIf="current.locations.length > 0; else noLocations">
                <div class="location-list">
                  <article *ngFor="let location of current.locations" class="location-point"
                    [class.start-point]="location.eventType === 'START'"
                    [class.stop-point]="location.eventType === 'STOP'">
                    <span class="location-marker" aria-hidden="true"><mat-icon>place</mat-icon></span>
                    <div class="location-copy">
                      <strong>{{ getLocationLabel(location.eventType) }}</strong>
                      <span class="coordinates">{{ location.latitude | number:'1.4-6' }}, {{ location.longitude | number:'1.4-6' }}</span>
                      <time>{{ location.eventTimestamp | date:'medium' }}</time>
                    </div>
                  </article>
                </div>
                <div #mapContainer class="map-container" role="img"
                  aria-label="Map showing labeled START and STOP location markers"></div>
                <p class="map-caption">Map markers are labeled by event type. Coordinates are shown above for precision.</p>
              </ng-container>
              <ng-template #noLocations>
                <div class="inline-empty location-empty">
                  <mat-icon>location_off</mat-icon>
                  <span>No location points were provided for this recording.</span>
                </div>
              </ng-template>
            </mat-card-content>
          </mat-card>

          <mat-card class="tags-card" appearance="outlined">
            <mat-card-header>
              <mat-card-title>Tags</mat-card-title>
              <mat-card-subtitle>Labels associated with this recording</mat-card-subtitle>
            </mat-card-header>
            <mat-card-content>
              <div *ngIf="current.tags.length > 0; else noTags" class="tags-list">
                <div *ngFor="let tag of current.tags" class="tag-item">
                  <mat-chip color="primary">{{ tag.name }}</mat-chip>
                  <button *ngIf="isAdmin" mat-icon-button class="remove-tag-button" type="button"
                    [attr.aria-label]="'Remove tag ' + tag.name" (click)="removeTag(tag.id)" [disabled]="tagSaving">
                    <mat-icon>close</mat-icon>
                  </button>
                </div>
              </div>
              <ng-template #noTags><div class="inline-empty"><mat-icon>label_off</mat-icon><span>No tags have been added.</span></div></ng-template>
              <div *ngIf="tagError" class="inline-error" role="alert">{{ tagError }}</div>
              <form *ngIf="isAdmin" class="add-tag" (ngSubmit)="addTag()">
                <mat-form-field appearance="outline">
                  <mat-label>Add a tag</mat-label>
                  <input matInput name="newTagName" [(ngModel)]="newTagName" maxlength="50"
                    placeholder="e.g. Follow-up">
                </mat-form-field>
                <button mat-flat-button color="primary" type="submit"
                  [disabled]="tagSaving || !newTagName.trim()">
                  <mat-icon>add</mat-icon>Add tag
                </button>
              </form>
            </mat-card-content>
          </mat-card>
        </div>
      </ng-container>
    </div>
  `,
  styles: []
})
export class RecordingDetailComponent implements OnInit, OnDestroy {
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  private readonly apiService = inject(ApiService);
  private mediaSubscription: Subscription | null = null;
  private tagSubscription: Subscription | null = null;
  private uploadSubscription: Subscription | null = null;
  private map: OlMap | null = null;
  private currentMapElement: HTMLDivElement | null = null;
  private audioContext: AudioContext | null = null;
  private analyser: AnalyserNode | null = null;
  private audioSource: MediaElementAudioSourceNode | null = null;
  private visualizerAudioElement: HTMLAudioElement | null = null;
  private animationFrameId: number | null = null;
  private readonly maxAudioFileSizeBytes = 50 * 1024 * 1024;
  private readonly allowedAudioExtensions = ['mp3', 'wav', 'm4a', 'ogg'];

  readonly authService = inject(AuthService);
  recording: RecordingDetailDTO | null = null;
  recordingId = 0;
  newTagName = '';
  loading = true;
  error = '';
  mediaLoading = false;
  mediaError = '';
  audioUrl: string | null = null;
  isPlaying = false;
  hasLiveSignal = false;
  audioDuration = 0;
  currentTime = 0;
  waveformBars = Array.from({ length: 44 }, () => 4);
  selectedAudioFile: File | null = null;
  uploading = false;
  uploadProgress: number | null = null;
  uploadSuccess = '';
  uploadError = '';
  tagSaving = false;
  tagError = '';

  @ViewChild('audioFileInput')
  private audioFileInput?: ElementRef<HTMLInputElement>;

  @ViewChild('audioPlayer')
  private audioElement?: ElementRef<HTMLAudioElement>;

  @ViewChild('mapContainer')
  set mapContainer(element: ElementRef<HTMLDivElement> | undefined) {
    if (element && this.recording?.locations.length) {
      this.renderMap(element.nativeElement);
    }
  }

  get isAdmin(): boolean {
    return this.authService.isAdmin();
  }

  ngOnInit(): void {
    this.route.paramMap.pipe(
      map(params => Number(params.get('id'))),
      distinctUntilChanged(),
      tap(id => {
        this.recordingId = id;
        this.resetForRecordingChange();
      }),
      switchMap(id => this.fetchRecording(id)),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(result => this.applyRecordingResult(result));
  }

  ngOnDestroy(): void {
    this.resetForRecordingChange();
  }

  reload(): void {
    this.resetForRecordingChange();
    this.fetchRecording(this.recordingId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(result => this.applyRecordingResult(result));
  }

  retryMedia(): void {
    if (this.recording?.mediaAvailable) {
      this.loadMedia(this.recording.id);
    }
  }

  onAudioFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0] ?? null;
    this.selectedAudioFile = null;
    this.uploadError = '';
    this.uploadSuccess = '';
    this.uploadProgress = null;
    if (!file) return;

    const extension = file.name.split('.').pop()?.toLowerCase();
    if (!extension || !this.allowedAudioExtensions.includes(extension)) {
      this.uploadError = 'Choose an MP3, WAV, M4A, or OGG audio file.';
      input.value = '';
      return;
    }
    if (file.size > this.maxAudioFileSizeBytes) {
      this.uploadError = 'Audio files must be 50 MB or smaller.';
      input.value = '';
      return;
    }

    this.selectedAudioFile = file;
  }

  uploadSelectedMedia(): void {
    if (!this.recording || !this.selectedAudioFile || this.uploading) return;

    const file = this.selectedAudioFile;
    this.uploading = true;
    this.uploadProgress = 0;
    this.uploadError = '';
    this.uploadSuccess = '';
    this.uploadSubscription?.unsubscribe();
    this.uploadSubscription = this.apiService.uploadMedia(this.recording.id, file).subscribe({
      next: event => {
        if (event.type === HttpEventType.UploadProgress) {
          this.uploadProgress = event.total ? Math.round((event.loaded / event.total) * 100) : null;
        } else if (event.type === HttpEventType.Response) {
          this.uploading = false;
          this.uploadProgress = 100;
          this.uploadSuccess = 'Audio uploaded successfully.';
          this.selectedAudioFile = null;
          if (this.audioFileInput) this.audioFileInput.nativeElement.value = '';
          this.refreshRecordingAfterUpload();
        }
      },
      error: () => {
        this.uploading = false;
        this.uploadProgress = null;
        this.uploadError = 'Unable to upload audio. Check the file format and size, then try again.';
      }
    });
  }

  onAudioError(): void {
    this.mediaLoading = false;
    this.isPlaying = false;
    this.releaseAudioGraph();
    this.mediaError = 'This audio file could not be played.';
  }

  togglePlayback(): void {
    const audio = this.audioElement?.nativeElement;
    if (!audio) return;
    if (this.isPlaying) {
      audio.pause();
      return;
    }
    try {
      const playRequest = audio.play();
      if (playRequest) {
        void playRequest.catch(() => {
          this.isPlaying = false;
          this.mediaError = 'This audio file could not be played.';
        });
      }
    } catch {
      this.mediaError = 'This audio file could not be played.';
    }
  }

  onAudioPlay(audio: HTMLAudioElement): void {
    this.isPlaying = true;
    this.setupAudioAnalyser(audio);
    if (this.audioContext?.state === 'suspended') {
      void this.audioContext.resume().catch(() => this.hasLiveSignal = false);
    }
    this.animateWaveform();
  }

  onAudioPause(): void {
    this.isPlaying = false;
    this.stopWaveformAnimation();
  }

  onAudioEnded(audio: HTMLAudioElement): void {
    this.onAudioPause();
    this.currentTime = this.audioDuration || audio.currentTime;
  }

  onAudioMetadata(audio: HTMLAudioElement): void {
    this.audioDuration = Number.isFinite(audio.duration) ? audio.duration : 0;
    this.currentTime = Number.isFinite(audio.currentTime) ? audio.currentTime : 0;
  }

  onAudioTimeUpdate(audio: HTMLAudioElement): void {
    if (Number.isFinite(audio.currentTime)) this.currentTime = audio.currentTime;
  }

  seekAudio(event: Event): void {
    const audio = this.audioElement?.nativeElement;
    if (!audio) return;
    const seekTime = Number((event.target as HTMLInputElement).value);
    if (!Number.isFinite(seekTime)) return;
    audio.currentTime = seekTime;
    this.currentTime = seekTime;
  }

  formatAudioTime(seconds: number): string {
    if (!Number.isFinite(seconds) || seconds < 0) return '--:--';
    const totalSeconds = Math.floor(seconds);
    return `${Math.floor(totalSeconds / 60)}:${String(totalSeconds % 60).padStart(2, '0')}`;
  }

  updateWaveformFromSamples(samples: Uint8Array): void {
    const barCount = this.waveformBars.length;
    this.waveformBars = Array.from({ length: barCount }, (_, barIndex) => {
      const start = Math.floor(barIndex * samples.length / barCount);
      const end = Math.max(start + 1, Math.floor((barIndex + 1) * samples.length / barCount));
      let sumOfSquares = 0;
      for (let index = start; index < end && index < samples.length; index += 1) {
        const amplitude = (samples[index] - 128) / 128;
        sumOfSquares += amplitude * amplitude;
      }
      const sampleCount = Math.max(1, Math.min(end, samples.length) - start);
      const rms = Math.sqrt(sumOfSquares / sampleCount);
      return Math.max(4, Math.round(4 + Math.min(rms, 1) * 38));
    });
  }

  getLocationLabel(eventType: string): string {
    if (eventType === 'START') return 'Start location';
    if (eventType === 'STOP') return 'Stop location';
    return `${eventType} location`;
  }

  addTag(): void {
    const tagName = this.newTagName.trim();
    if (!this.isAdmin || !this.recording || !tagName || this.tagSaving) return;

    this.tagSaving = true;
    this.tagError = '';
    this.tagSubscription = this.apiService.addTag(this.recording.id, tagName).subscribe({
      next: tags => {
        if (this.recording) this.recording.tags = tags;
        this.newTagName = '';
        this.tagSaving = false;
      },
      error: () => {
        this.tagError = 'Unable to add this tag. Please try again.';
        this.tagSaving = false;
      }
    });
  }

  removeTag(tagId: number): void {
    if (!this.isAdmin || !this.recording || this.tagSaving) return;

    this.tagSaving = true;
    this.tagError = '';
    this.tagSubscription = this.apiService.removeTag(this.recording.id, tagId).subscribe({
      next: tags => {
        if (this.recording) this.recording.tags = tags;
        this.tagSaving = false;
      },
      error: () => {
        this.tagError = 'Unable to remove this tag. Please try again.';
        this.tagSaving = false;
      }
    });
  }

  private fetchRecording(id: number) {
    if (!Number.isInteger(id) || id < 1) {
      return of({ recording: null, error: 'The recording ID is invalid.' });
    }
    return this.apiService.getRecording(id).pipe(
      map(recording => ({ recording, error: '' })),
      catchError(() => of({ recording: null, error: 'Unable to load this recording. It may have been removed or you may not have access.' }))
    );
  }

  private applyRecordingResult(result: { recording: RecordingDetailDTO | null; error: string }): void {
    this.loading = false;
    this.recording = result.recording;
    this.error = result.error;
    if (this.recording?.mediaAvailable) {
      this.loadMedia(this.recording.id);
    }
  }

  private loadMedia(recordingId: number): void {
    this.mediaSubscription?.unsubscribe();
    this.revokeAudioUrl();
    this.mediaError = '';
    this.mediaLoading = true;
    this.mediaSubscription = this.apiService.getMedia(recordingId).subscribe({
      next: blob => {
        this.audioUrl = URL.createObjectURL(blob);
        this.mediaLoading = false;
      },
      error: () => {
        this.mediaLoading = false;
        this.mediaError = 'Unable to load the audio file.';
      }
    });
  }

  private refreshRecordingAfterUpload(): void {
    this.mediaSubscription?.unsubscribe();
    this.revokeAudioUrl();
    this.mediaError = '';
    this.apiService.getRecording(this.recordingId)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: recording => {
          this.recording = recording;
          if (recording.mediaAvailable) this.loadMedia(recording.id);
        },
        error: () => {
          this.uploadError = 'Audio uploaded, but recording details could not be refreshed. Reload the page to play it.';
        }
      });
  }

  private resetForRecordingChange(): void {
    this.loading = true;
    this.error = '';
    this.recording = null;
    this.mediaLoading = false;
    this.mediaError = '';
    this.selectedAudioFile = null;
    this.uploading = false;
    this.uploadProgress = null;
    this.uploadSuccess = '';
    this.uploadError = '';
    this.tagError = '';
    this.tagSaving = false;
    this.newTagName = '';
    this.mediaSubscription?.unsubscribe();
    this.mediaSubscription = null;
    this.uploadSubscription?.unsubscribe();
    this.uploadSubscription = null;
    if (this.audioFileInput) this.audioFileInput.nativeElement.value = '';
    this.tagSubscription?.unsubscribe();
    this.tagSubscription = null;
    this.revokeAudioUrl();
    this.disposeMap();
  }

  private revokeAudioUrl(): void {
    this.isPlaying = false;
    this.audioDuration = 0;
    this.currentTime = 0;
    this.waveformBars = Array.from({ length: 44 }, () => 4);
    this.releaseAudioGraph();
    if (this.audioUrl) {
      URL.revokeObjectURL(this.audioUrl);
      this.audioUrl = null;
    }
  }

  private setupAudioAnalyser(audio: HTMLAudioElement): void {
    if (this.visualizerAudioElement === audio && this.analyser) return;
    this.releaseAudioGraph();
    if (typeof window.AudioContext === 'undefined') return;

    try {
      this.audioContext = new window.AudioContext();
      this.analyser = this.audioContext.createAnalyser();
      this.analyser.fftSize = 128;
      this.audioSource = this.audioContext.createMediaElementSource(audio);
      this.audioSource.connect(this.analyser);
      this.analyser.connect(this.audioContext.destination);
      this.visualizerAudioElement = audio;
      this.hasLiveSignal = true;
    } catch {
      this.releaseAudioGraph();
    }
  }

  private animateWaveform(): void {
    if (!this.analyser || this.animationFrameId !== null) return;
    const samples = new Uint8Array(this.analyser.fftSize);
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      this.analyser.getByteTimeDomainData(samples);
      this.updateWaveformFromSamples(samples);
      return;
    }
    const renderFrame = (): void => {
      if (!this.isPlaying || !this.analyser) {
        this.animationFrameId = null;
        return;
      }
      this.analyser.getByteTimeDomainData(samples);
      this.updateWaveformFromSamples(samples);
      this.animationFrameId = window.requestAnimationFrame(renderFrame);
    };
    this.animationFrameId = window.requestAnimationFrame(renderFrame);
  }

  private stopWaveformAnimation(): void {
    if (this.animationFrameId !== null) {
      window.cancelAnimationFrame(this.animationFrameId);
      this.animationFrameId = null;
    }
  }

  private releaseAudioGraph(): void {
    this.stopWaveformAnimation();
    try {
      this.audioSource?.disconnect();
      this.analyser?.disconnect();
    } catch {
      // The audio graph may already be disconnected by the browser.
    }
    const context = this.audioContext;
    this.audioContext = null;
    this.analyser = null;
    this.audioSource = null;
    this.visualizerAudioElement = null;
    this.hasLiveSignal = false;
    if (context && context.state !== 'closed') {
      void context.close().catch(() => undefined);
    }
  }

  private renderMap(element: HTMLDivElement): void {
    if (this.currentMapElement === element || !this.recording?.locations.length) return;
    this.disposeMap();
    const features = this.recording.locations.map(location => new Feature({
      geometry: new Point(fromLonLat([location.longitude, location.latitude])),
      eventType: location.eventType
    }));
    const vectorSource = new VectorSource({ features });
    const markerLayer = new VectorLayer({
      source: vectorSource,
      style: feature => {
        const eventType = String(feature.get('eventType'));
        const isStart = eventType === 'START';
        const color = isStart ? '#16a34a' : '#dc2626';
        return new Style({
          image: new CircleStyle({
            radius: 8,
            fill: new Fill({ color }),
            stroke: new Stroke({ color: '#ffffff', width: 3 })
          }),
          text: new Text({
            text: eventType,
            offsetY: -18,
            font: '700 12px sans-serif',
            fill: new Fill({ color: '#172033' }),
            stroke: new Stroke({ color: '#ffffff', width: 3 })
          })
        });
      }
    });
    const firstLocation = this.recording.locations[0];
    this.map = new OlMap({
      target: element,
      layers: [new TileLayer({ source: new OSM() }), markerLayer],
      view: new View({
        center: fromLonLat([firstLocation.longitude, firstLocation.latitude]),
        zoom: 12
      })
    });
    if (features.length > 1) {
      this.map.getView().fit(vectorSource.getExtent(), { padding: [40, 40, 40, 40], maxZoom: 14 });
    }
    this.currentMapElement = element;
  }

  private disposeMap(): void {
    this.map?.setTarget(undefined);
    this.map = null;
    this.currentMapElement = null;
  }
}
