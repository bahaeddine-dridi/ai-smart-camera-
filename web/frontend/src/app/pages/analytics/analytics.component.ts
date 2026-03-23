import { CommonModule, isPlatformBrowser } from '@angular/common';
import { AfterViewInit, Component, ElementRef, OnDestroy, PLATFORM_ID, ViewChild, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';
import Chart from 'chart.js/auto';
import { ApiService } from '../../core/services/api.service';

@Component({
  selector: 'app-analytics',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './analytics.component.html',
  styleUrl: './analytics.component.scss',
})
export class AnalyticsComponent implements AfterViewInit, OnDestroy {
  private readonly api = inject(ApiService);
  private readonly platformId = inject(PLATFORM_ID);

  @ViewChild('attendanceChart') attendanceChartRef!: ElementRef<HTMLCanvasElement>;
  @ViewChild('colorChart') colorChartRef!: ElementRef<HTMLCanvasElement>;

  readonly loading = signal(true);
  readonly error = signal('');

  private attendanceChart?: Chart;
  private colorChart?: Chart;

  ngAfterViewInit(): void {
    if (!isPlatformBrowser(this.platformId)) {
      this.loading.set(false);
      return;
    }
    this.load();
  }

  ngOnDestroy(): void {
    this.attendanceChart?.destroy();
    this.colorChart?.destroy();
  }

  private load(): void {
    forkJoin({
      attendance: this.api.getAttendance(),
      clothes: this.api.getClothesStats(),
    }).subscribe({
      next: ({ attendance, clothes }) => {
        this.loading.set(false);
        this.renderAttendance(attendance);
        this.renderColors(clothes);
      },
      error: () => {
        this.loading.set(false);
        this.error.set('Failed to load analytics data.');
      },
    });
  }

  private renderAttendance(rows: { status: 'IN' | 'OUT' }[]): void {
    if (!this.attendanceChartRef?.nativeElement) {
      return;
    }

    const inCount = rows.filter((row) => row.status === 'IN').length;
    const outCount = rows.filter((row) => row.status === 'OUT').length;

    this.attendanceChart?.destroy();
    this.attendanceChart = new Chart(this.attendanceChartRef.nativeElement, {
      type: 'bar',
      data: {
        labels: ['IN', 'OUT'],
        datasets: [
          {
            data: [inCount, outCount],
            backgroundColor: ['#22c55e', '#ef4444'],
          },
        ],
      },
      options: {
        plugins: { legend: { display: false } },
      },
    });
  }

  private renderColors(rows: { color: string; count: number }[]): void {
    if (!this.colorChartRef?.nativeElement) {
      return;
    }

    const grouped = rows.reduce<Record<string, number>>((acc, row) => {
      acc[row.color] = (acc[row.color] || 0) + row.count;
      return acc;
    }, {});

    this.colorChart?.destroy();
    this.colorChart = new Chart(this.colorChartRef.nativeElement, {
      type: 'line',
      data: {
        labels: Object.keys(grouped),
        datasets: [
          {
            label: 'Color Counts',
            data: Object.values(grouped),
            borderColor: '#f59e0b',
            backgroundColor: 'rgba(245, 158, 11, 0.35)',
            fill: true,
            tension: 0.35,
          },
        ],
      },
    });
  }
}
