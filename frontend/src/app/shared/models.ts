export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  token: string;
  username: string;
  role: string;
  agentId: string | null;
}

export interface RecordingDTO {
  id: number;
  sessionId: string;
  agentId: string;
  caller: string;
  callee: string;
  startTime: string;
  endTime: string | null;
  duration: number | null;
  status: string;
  mediaAvailable: boolean;
  createdAt: string;
}

export interface LocationDTO {
  id: number;
  latitude: number;
  longitude: number;
  eventTimestamp: string;
  eventType: string;
}

export interface TagDTO {
  id: number;
  name: string;
}

export interface RecordingDetailDTO {
  id: number;
  sessionId: string;
  agentId: string;
  caller: string;
  callee: string;
  startTime: string;
  endTime: string | null;
  duration: number | null;
  status: string;
  mediaAvailable: boolean;
  transcription: string | null;
  summary: string | null;
  createdAt: string;
  updatedAt: string;
  locations: LocationDTO[];
  tags: TagDTO[];
}

export interface PaginatedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface TagRequest {
  name: string;
}
