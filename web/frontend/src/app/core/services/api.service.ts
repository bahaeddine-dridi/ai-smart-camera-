import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  Attendance,
  Camera,
  ClothesStats,
  DashboardStats,
  Employee,
  EmployeeRequest,
  FaceRegisterRequest,
  FaceRegisterResponse,
  LiveAnalysisRequest,
  LiveAnalysisResponse,
} from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = 'http://localhost:8080/api';

  getDashboardStats(): Observable<DashboardStats> {
    return this.http.get<DashboardStats>(`${this.baseUrl}/dashboard/stats`);
  }

  getEmployees(): Observable<Employee[]> {
    return this.http.get<Employee[]>(`${this.baseUrl}/employees`);
  }

  createEmployee(payload: EmployeeRequest): Observable<Employee> {
    return this.http.post<Employee>(`${this.baseUrl}/employees`, payload);
  }

  updateEmployee(id: number, payload: EmployeeRequest): Observable<Employee> {
    return this.http.put<Employee>(`${this.baseUrl}/employees/${id}`, payload);
  }

  deleteEmployee(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/employees/${id}`);
  }

  getAttendance(date?: string, employeeId?: number): Observable<Attendance[]> {
    let params = new HttpParams();
    if (date) {
      params = params.set('date', date);
    }
    if (employeeId !== undefined && employeeId !== null) {
      params = params.set('employeeId', employeeId);
    }
    return this.http.get<Attendance[]>(`${this.baseUrl}/attendance`, { params });
  }

  getClothesStats(date?: string): Observable<ClothesStats[]> {
    let params = new HttpParams();
    if (date) {
      params = params.set('date', date);
    }
    return this.http.get<ClothesStats[]>(`${this.baseUrl}/clothes-stats`, { params });
  }

  getCameras(): Observable<Camera[]> {
    return this.http.get<Camera[]>(`${this.baseUrl}/cameras`);
  }

  analyzeLive(payload: LiveAnalysisRequest): Observable<LiveAnalysisResponse> {
    return this.http.post<LiveAnalysisResponse>(`${this.baseUrl}/ai/live-analyze`, payload);
  }

  registerFace(payload: FaceRegisterRequest): Observable<FaceRegisterResponse> {
    return this.http.post<FaceRegisterResponse>(`${this.baseUrl}/ai/register-face`, payload);
  }
}
