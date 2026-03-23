export interface Employee {
  id: number;
  name: string;
  externalId: string;
  role: string;
  faceEmbedding: string | null;
  active: boolean;
}

export interface EmployeeRequest {
  name: string;
  externalId: string;
  role: string;
  faceEmbedding?: string | null;
  active: boolean;
}

export interface Attendance {
  id: number;
  employeeId: number;
  employeeName: string;
  cameraId: string;
  timestamp: string;
  status: 'IN' | 'OUT';
}

export interface Camera {
  id: number;
  type: 'FACE' | 'COLOR';
  location: string;
}

export interface ClothesStats {
  id: number;
  color: string;
  count: number;
  cameraId: string;
  timestamp: string;
}

export interface DashboardStats {
  totalEmployees: number;
  totalPresent: number;
  totalCameras: number;
  colorStats: Record<string, number>;
}

export interface LiveAnalysisRequest {
  cameraId: string;
  timestamp?: string;
  imageBase64: string;
}

export interface LiveAnalysisResponse {
  cameraId: string;
  timestamp: string;
  employeeId: string;
  confidence: number;
  color: string;
  count: number;
  message: string;
}

export interface FaceRegisterRequest {
  employeeId: string;
  cameraId: string;
  timestamp?: string;
  imageBase64: string;
}

export interface FaceRegisterResponse {
  employeeId: string;
  status: string;
  message: string;
}
