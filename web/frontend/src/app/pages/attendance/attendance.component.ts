import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { ApiService } from '../../core/services/api.service';
import { Attendance } from '../../core/models/api.models';

@Component({
  selector: 'app-attendance',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './attendance.component.html',
  styleUrl: './attendance.component.scss',
})
export class AttendanceComponent {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);

  readonly rows = signal<Attendance[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');

  readonly filterForm = this.fb.group({
    date: [''],
    employeeId: [''],
  });

  constructor() {
    this.load();
  }

  load(): void {
    const date = this.filterForm.value.date || undefined;
    const employeeIdRaw = this.filterForm.value.employeeId;
    const employeeId = employeeIdRaw ? Number(employeeIdRaw) : undefined;

    this.loading.set(true);
    this.api.getAttendance(date ?? undefined, employeeId).subscribe({
      next: (data) => {
        this.rows.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Failed to load attendance rows.');
        this.loading.set(false);
      },
    });
  }

  reset(): void {
    this.filterForm.reset({ date: '', employeeId: '' });
    this.load();
  }
}
