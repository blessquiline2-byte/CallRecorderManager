import { TestBed } from '@angular/core/testing';
import { HttpEvent, HttpEventType, HttpResponse, HttpUploadProgressEvent } from '@angular/common/http';
import { provideNoopAnimations } from '@angular/platform-browser/animations';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { BehaviorSubject, of, Subject, throwError } from 'rxjs';
import Feature from 'ol/Feature';
import OlMap from 'ol/Map';
import VectorLayer from 'ol/layer/Vector';
import { AuthService } from '../../core/auth/auth.service';
import { ApiService } from '../../core/services/api.service';
import { LocationDTO, RecordingDetailDTO, TagDTO } from '../../shared/models';
import { RecordingDetailComponent } from './recording-detail.component';

const locations: LocationDTO[] = [
  { id: 1, latitude: -33.934, longitude: 18.861, eventTimestamp: '2026-11-13T08:21:32Z', eventType: 'START' },
  { id: 2, latitude: -33.937, longitude: 18.865, eventTimestamp: '2026-11-13T08:29:05Z', eventType: 'STOP' }
];

function detail(overrides: Partial<RecordingDetailDTO> = {}): RecordingDetailDTO {
  return {
    id: 7,
    sessionId: 'sess-123',
    agentId: 'a-42',
    caller: '+12025550123',
    callee: '+12025559876',
    startTime: '2026-11-13T08:21:32Z',
    endTime: '2026-11-13T08:29:05Z',
    duration: 453,
    status: 'COMPLETED',
    mediaAvailable: false,
    transcription: null,
    summary: null,
    createdAt: '2026-11-13T08:21:32Z',
    updatedAt: '2026-11-13T08:29:05Z',
    locations: [],
    tags: [],
    ...overrides
  };
}

function audioBlob(): Blob {
  const buffer = new ArrayBuffer(46);
  const view = new DataView(buffer);
  const writeText = (offset: number, value: string): void => {
    [...value].forEach((character, index) => view.setUint8(offset + index, character.charCodeAt(0)));
  };
  writeText(0, 'RIFF');
  view.setUint32(4, 38, true);
  writeText(8, 'WAVE');
  writeText(12, 'fmt ');
  view.setUint32(16, 16, true);
  view.setUint16(20, 1, true);
  view.setUint16(22, 1, true);
  view.setUint32(24, 8000, true);
  view.setUint32(28, 16000, true);
  view.setUint16(32, 2, true);
  view.setUint16(34, 16, true);
  writeText(36, 'data');
  view.setUint32(40, 2, true);
  view.setInt16(44, 0, true);
  return new Blob([buffer], { type: 'audio/wav' });
}

describe('RecordingDetailComponent', () => {
  let apiService: jasmine.SpyObj<ApiService>;
  let routeParams: BehaviorSubject<ReturnType<typeof convertToParamMap>>;
  let recording: RecordingDetailDTO;

  beforeEach(async () => {
    recording = detail();
    routeParams = new BehaviorSubject(convertToParamMap({ id: '7' }));
    apiService = jasmine.createSpyObj<ApiService>('ApiService', ['getRecording', 'getMedia', 'uploadMedia', 'addTag', 'removeTag']);
    apiService.getRecording.and.returnValue(of(recording));
    apiService.getMedia.and.returnValue(of(audioBlob()));
    apiService.addTag.and.returnValue(of([]));
    apiService.removeTag.and.returnValue(of([]));
    await TestBed.configureTestingModule({
      imports: [RecordingDetailComponent],
      providers: [
        provideRouter([]),
        provideNoopAnimations(),
        { provide: ActivatedRoute, useValue: { paramMap: routeParams.asObservable(), snapshot: { paramMap: convertToParamMap({ id: '7' }) } } },
        { provide: ApiService, useValue: apiService }
      ]
    }).compileComponents();
  });

  it('shows START and STOP coordinates and timestamps on a labeled map', async () => {
    recording = detail({ locations, mediaAvailable: true });
    apiService.getRecording.and.returnValue(of(recording));
    const createObjectUrl = spyOn(URL, 'createObjectURL').and.callThrough();
    const fixture = TestBed.createComponent(RecordingDetailComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Start location');
    expect(fixture.nativeElement.textContent).toContain('Stop location');
    expect(fixture.nativeElement.textContent).toContain('-33.934');
    expect(fixture.nativeElement.textContent).toContain('-33.937');
    expect(fixture.nativeElement.querySelectorAll('.location-copy time').length).toBe(2);
    expect(fixture.nativeElement.querySelector('.map-container .ol-viewport')).toBeTruthy();
    const audio = fixture.nativeElement.querySelector('audio') as HTMLAudioElement | null;
    expect(audio).toBeTruthy();
    expect(audio?.src).toContain('blob:');
    expect(apiService.getMedia).toHaveBeenCalledWith(7);

    const map = (fixture.componentInstance as unknown as { map: OlMap }).map;
    const markerLayer = map.getLayers().item(1) as VectorLayer<Feature>;
    expect(markerLayer.getSource()?.getFeatures().map(feature => feature.get('eventType'))).toEqual(['START', 'STOP']);
    expect(createObjectUrl).toHaveBeenCalled();
  });

  it('uses custom playback controls and renders a waveform that responds to audio samples', async () => {
    recording = detail({ mediaAvailable: true });
    apiService.getRecording.and.returnValue(of(recording));
    const fixture = TestBed.createComponent(RecordingDetailComponent);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();

    const waveform = fixture.nativeElement.querySelector('.audio-waveform') as HTMLElement | null;
    const audio = fixture.nativeElement.querySelector('audio') as HTMLAudioElement | null;
    const playButton = fixture.nativeElement.querySelector('.playback-toggle') as HTMLButtonElement | null;
    expect(waveform).toBeTruthy();
    expect(waveform?.classList.contains('is-playing')).toBeFalse();
    expect(waveform?.querySelectorAll('.waveform-bars span').length).toBeGreaterThan(30);
    expect(audio?.controls).toBeFalse();
    expect(playButton?.getAttribute('aria-label')).toBe('Play recording');

    const idleBars = fixture.componentInstance.waveformBars.slice();
    fixture.componentInstance.updateWaveformFromSamples(new Uint8Array(128).fill(255));
    fixture.detectChanges();
    expect(fixture.componentInstance.waveformBars).not.toEqual(idleBars);
    expect(fixture.nativeElement.querySelector('.waveform-bars span')?.getAttribute('style')).toContain('height: 42px');

    const playSpy = audio ? spyOn(audio, 'play').and.returnValue(Promise.resolve()) : null;
    playButton?.click();
    expect(playSpy).toHaveBeenCalled();

    audio?.dispatchEvent(new Event('play'));
    fixture.detectChanges();
    expect(waveform?.classList.contains('is-playing')).toBeTrue();
    expect(playButton?.getAttribute('aria-label')).toBe('Pause recording');

    const pauseSpy = audio ? spyOn(audio, 'pause') : null;
    playButton?.click();
    expect(pauseSpy).toHaveBeenCalled();
    audio?.dispatchEvent(new Event('pause'));
    fixture.detectChanges();
    expect(waveform?.classList.contains('is-playing')).toBeFalse();
    fixture.destroy();
  });

  it('shows graceful no-location and no-media states', () => {
    const fixture = TestBed.createComponent(RecordingDetailComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No location points were provided');
    expect(fixture.nativeElement.textContent).toContain('No audio file is attached');
    expect(fixture.nativeElement.querySelector('.map-container')).toBeNull();
    expect(fixture.nativeElement.querySelector('audio')).toBeNull();
    expect(apiService.getMedia).not.toHaveBeenCalled();
  });

  it('lets an authenticated user upload audio and refreshes the player', () => {
    recording = detail();
    const updatedRecording = detail({ mediaAvailable: true });
    apiService.getRecording.and.returnValues(of(recording), of(updatedRecording));
    const uploadEvents = new Subject<HttpEvent<void>>();
    apiService.uploadMedia.and.returnValue(uploadEvents);

    const fixture = TestBed.createComponent(RecordingDetailComponent);
    fixture.detectChanges();
    const file = new File(['audio'], 'call.wav', { type: 'audio/wav' });
    const fileInput = fixture.nativeElement.querySelector('input[type="file"]') as HTMLInputElement | null;
    expect(fileInput).toBeTruthy();
    if (!fileInput) return;

    Object.defineProperty(fileInput, 'files', { configurable: true, value: [file] });
    fileInput.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    (fixture.nativeElement.querySelector('.upload-audio-button') as HTMLButtonElement).click();
    uploadEvents.next({ type: HttpEventType.UploadProgress, loaded: 50, total: 100 } as HttpUploadProgressEvent);
    fixture.detectChanges();

    expect(apiService.uploadMedia).toHaveBeenCalledWith(7, file);
    expect(fixture.nativeElement.textContent).toContain('50%');
    uploadEvents.next(new HttpResponse<void>({ status: 200 }));
    fixture.detectChanges();
    expect(apiService.getRecording).toHaveBeenCalledTimes(2);
    expect(apiService.getMedia).toHaveBeenCalledWith(7);
    expect(fixture.nativeElement.textContent).toContain('Audio uploaded successfully');
    expect(fixture.nativeElement.querySelector('audio')).toBeTruthy();
  });

  it('rejects unsupported audio formats before submitting an upload', () => {
    const fixture = TestBed.createComponent(RecordingDetailComponent);
    fixture.detectChanges();
    const file = new File(['not audio'], 'notes.txt', { type: 'text/plain' });
    const fileInput = fixture.nativeElement.querySelector('input[type="file"]') as HTMLInputElement;
    Object.defineProperty(fileInput, 'files', { configurable: true, value: [file] });
    fileInput.dispatchEvent(new Event('change'));
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Choose an MP3, WAV, M4A, or OGG audio file');
    expect((fixture.nativeElement.querySelector('.upload-audio-button') as HTMLButtonElement).disabled).toBeTrue();
    fixture.componentInstance.uploadSelectedMedia();
    expect(apiService.uploadMedia).not.toHaveBeenCalled();
  });

  it('shows tag mutations only to ADMIN users', () => {
    const tag: TagDTO = { id: 5, name: 'follow-up' };
    recording = detail({ tags: [tag] });
    apiService.getRecording.and.returnValue(of(recording));
    TestBed.inject(AuthService).login('admin-token', { username: 'admin', role: 'ADMIN', agentId: null });
    const adminFixture = TestBed.createComponent(RecordingDetailComponent);
    adminFixture.detectChanges();
    expect(adminFixture.nativeElement.querySelector('.add-tag')).toBeTruthy();
    expect(adminFixture.nativeElement.querySelector('.remove-tag-button')).toBeTruthy();
    adminFixture.destroy();

    TestBed.inject(AuthService).login('agent-token', { username: 'agent1', role: 'AGENT', agentId: 'a-42' });
    const agentFixture = TestBed.createComponent(RecordingDetailComponent);
    agentFixture.detectChanges();
    expect(agentFixture.nativeElement.textContent).toContain('follow-up');
    expect(agentFixture.nativeElement.querySelector('.add-tag')).toBeNull();
    expect(agentFixture.nativeElement.querySelector('.remove-tag-button')).toBeNull();
    agentFixture.componentInstance.addTag();
    agentFixture.componentInstance.removeTag(tag.id);
    expect(apiService.addTag).not.toHaveBeenCalled();
    expect(apiService.removeTag).not.toHaveBeenCalled();
  });

  it('lets ADMIN users add and remove tags', () => {
    const tag: TagDTO = { id: 5, name: 'follow-up' };
    const addedTag: TagDTO = { id: 6, name: 'reviewed' };
    recording = detail({ tags: [tag] });
    apiService.getRecording.and.returnValue(of(recording));
    apiService.addTag.and.returnValue(of([tag, addedTag]));
    apiService.removeTag.and.returnValue(of([addedTag]));
    TestBed.inject(AuthService).login('admin-token', { username: 'admin', role: 'ADMIN', agentId: null });
    const fixture = TestBed.createComponent(RecordingDetailComponent);
    fixture.detectChanges();
    fixture.componentInstance.newTagName = ' reviewed ';

    fixture.componentInstance.addTag();
    expect(apiService.addTag).toHaveBeenCalledWith(7, 'reviewed');
    expect(fixture.componentInstance.recording?.tags).toEqual([tag, addedTag]);

    fixture.componentInstance.removeTag(tag.id);
    expect(apiService.removeTag).toHaveBeenCalledWith(7, tag.id);
    expect(fixture.componentInstance.recording?.tags).toEqual([addedTag]);
  });

  it('shows a recording load error instead of leaving the page blank', () => {
    apiService.getRecording.and.returnValue(throwError(() => new Error('not found')));
    const fixture = TestBed.createComponent(RecordingDetailComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('[role="alert"]')).toBeTruthy();
    expect(fixture.nativeElement.textContent).toContain('Unable to load this recording');
    expect(fixture.nativeElement.textContent).toContain('Try again');
  });

  it('revokes the protected audio object URL when the recording changes and on destroy', () => {
    recording = detail({ mediaAvailable: true });
    apiService.getRecording.and.callFake(id => of(detail({ id, sessionId: `sess-${id}`, mediaAvailable: true })));
    const createObjectUrl = spyOn(URL, 'createObjectURL').and.returnValues('blob:first', 'blob:second');
    const revokeObjectUrl = spyOn(URL, 'revokeObjectURL');
    const fixture = TestBed.createComponent(RecordingDetailComponent);
    fixture.detectChanges();
    expect(createObjectUrl).toHaveBeenCalledTimes(1);

    routeParams.next(convertToParamMap({ id: '8' }));
    fixture.detectChanges();
    expect(revokeObjectUrl).toHaveBeenCalledWith('blob:first');
    expect(createObjectUrl).toHaveBeenCalledTimes(2);

    fixture.destroy();
    expect(revokeObjectUrl).toHaveBeenCalledWith('blob:second');
  });
});