// ───────────────────────────────────────────────────────────────────────────
// Shared API model interfaces. Mirror the backend DTOs exactly.
// ───────────────────────────────────────────────────────────────────────────

export type Role = 'PATIENT' | 'DOCTOR' | 'ADMIN';

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  expiresInMs: number;
  userId: number;
  role: Role;
  email: string;
  message?: string;
}

export interface LoginRequest    { email: string; password: string; }
export interface RegisterRequest { email: string; password: string; role: Role; phoneNumber?: string; }
export interface RefreshRequest  { refreshToken: string; }

// ── Slot / Appointment ───────────────────────────────────────────────
export type SlotStatus = 'AVAILABLE' | 'HELD' | 'BOOKED' | 'BLOCKED';

export interface Slot {
  slotId: number;
  doctorId: number;
  slotDate: string;       // ISO date
  startTime: string;      // HH:mm
  status: SlotStatus;
  heldByPatientId?: number | null;
  holdUntil?: string | null;
}

export type AppointmentStatus = 'SCHEDULED' | 'CANCELLED' | 'COMPLETED';

export interface Appointment {
  appointmentId: number;
  patientId: number;
  patientName: string;
  doctorId: number;
  doctorName: string;
  department: string;
  slotId: number;
  slotTime: string;
  appointmentDate: string;
  status: AppointmentStatus;
  message?: string;
}

export interface AppointmentRequest {
  patientId?: number;          // server overrides with JWT subject
  patientName: string;
  doctorId: number;
  doctorName: string;
  department: string;
  appointmentDate: string;
  slotId: number;
  slotTime: string;
}

// ── Medical history ──────────────────────────────────────────────────
export interface MedicalHistory {
  historyId: number;
  patientId: number;
  doctorId: number;
  appointmentId?: number;
  symptoms?: string;
  diagnosis?: string;
  notes?: string;
  followUpDate?: string;
  dateOfVisit: string;
  createdAt?: string;
  documents?: MedicalDocument[];
}

export interface MedicalDocument {
  documentId: number;
  historyId: number;
  fileUrl: string;
  fileType: string;
  scanType: string;
  uploadedAt: string;
}

/** Mirrors backend FileUploadResponse — returned by POST /api/documents/upload/{historyId} */
export interface FileUploadResponse {
  documentId: number;
  fileName:   string;
  fileUrl:    string;
  fileType:   string;
  scanType:   string;
  message:    string;
}

// ── Profiles ─────────────────────────────────────────────────────────
export interface PatientProfile {
  patientId: number;
  userId: number;
  name: string;
  bloodGroup?: string;
  age?: number;
  dateOfBirth?: string;
  contactDetails?: string;
  email?: string;
  isActive?: boolean;
  createdAt?: string;
}

export interface DoctorProfile {
  doctorId: number;
  userId: number;
  specialisationId?: number;
  qualificationLevel?: string;
  name: string;
  experience?: number;
  phoneNumber?: string;
  email?: string;
  roomNumber?: string;
  isEmployed?: boolean;
  employmentEndDate?: string;
  createdAt?: string;
}

export interface Specialisation {
  specialisationId: number;
  name: string;
  description?: string;
}

// ── Notifications ────────────────────────────────────────────────────
export interface Notification {
  notificationId: number;
  patientId: number;
  doctorId: number;
  recipientType: 'PATIENT' | 'DOCTOR' | 'BOTH';
  message: string;
  type: string;
  status: 'UNREAD' | 'READ';
  timestamp: string;
}

// ── Standard Spring Page response ────────────────────────────────────
export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;        // current page index
  size: number;
  first: boolean;
  last: boolean;
}

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
}
