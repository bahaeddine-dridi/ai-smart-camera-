import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../core/services/api.service';
import { Employee } from '../../core/models/api.models';

@Component({
  selector: 'app-employees',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './employees.component.html',
  styleUrl: './employees.component.scss',
})
export class EmployeesComponent {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);

  readonly employees = signal<Employee[]>([]);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly editingId = signal<number | null>(null);

  readonly form = this.fb.nonNullable.group({
    name: ['', [Validators.required]],
    externalId: ['', [Validators.required]],
    role: ['', [Validators.required]],
    faceEmbedding: [''],
    active: [true],
  });

  constructor() {
    this.load();
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.getEmployees().subscribe({
      next: (rows) => {
        this.employees.set(rows);
        this.loading.set(false);
      },
      error: () => {
        this.error.set('Failed to load employees.');
        this.loading.set(false);
      },
    });
  }

  startEdit(employee: Employee): void {
    this.editingId.set(employee.id);
    this.form.patchValue({
      name: employee.name,
      externalId: employee.externalId,
      role: employee.role,
      faceEmbedding: employee.faceEmbedding ?? '',
      active: employee.active,
    });
  }

  cancelEdit(): void {
    this.editingId.set(null);
    this.form.reset({ name: '', externalId: '', role: '', faceEmbedding: '', active: true });
  }

  submit(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const payload = this.form.getRawValue();
    const editingId = this.editingId();

    const request$ = editingId
      ? this.api.updateEmployee(editingId, payload)
      : this.api.createEmployee(payload);

    request$.subscribe({
      next: () => {
        this.cancelEdit();
        this.load();
      },
      error: () => {
        this.error.set('Failed to save employee.');
      },
    });
  }

  delete(id: number): void {
    if (!confirm('Delete this employee?')) {
      return;
    }

    this.api.deleteEmployee(id).subscribe({
      next: () => this.load(),
      error: () => {
        this.error.set('Failed to delete employee.');
      },
    });
  }
}
