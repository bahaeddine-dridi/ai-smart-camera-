import { Routes } from '@angular/router';
import { AnalyticsComponent } from './pages/analytics/analytics.component';
import { AttendanceComponent } from './pages/attendance/attendance.component';
import { DashboardComponent } from './pages/dashboard/dashboard.component';
import { EmployeesComponent } from './pages/employees/employees.component';
import { LiveCameraComponent } from './pages/live-camera/live-camera.component';

export const routes: Routes = [
	{ path: '', redirectTo: 'dashboard', pathMatch: 'full' },
	{ path: 'dashboard', component: DashboardComponent },
	{ path: 'employees', component: EmployeesComponent },
	{ path: 'attendance', component: AttendanceComponent },
	{ path: 'analytics', component: AnalyticsComponent },
	{ path: 'live-camera', component: LiveCameraComponent },
	{ path: '**', redirectTo: 'dashboard' },
];
