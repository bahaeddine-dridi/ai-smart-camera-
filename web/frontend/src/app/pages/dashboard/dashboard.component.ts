import { CommonModule, isPlatformBrowser } from '@angular/common';
import { AfterViewInit, Component, ElementRef, OnDestroy, PLATFORM_ID, ViewChild, inject, signal } from '@angular/core';
import { catchError, forkJoin, of } from 'rxjs';
import Chart from 'chart.js/auto';
import { ApiService } from '../../core/services/api.service';
import { Camera, DashboardStats } from '../../core/models/api.models';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.scss',
})
export class DashboardComponent implements AfterViewInit, OnDestroy {
  private readonly api = inject(ApiService);
  private readonly platformId = inject(PLATFORM_ID);

  @ViewChild('colorsChart') colorsChartRef!: ElementRef<HTMLCanvasElement>;

  readonly loading = signal(true);
  readonly error = signal('');
  readonly info = signal('');
  readonly stats = signal<DashboardStats | null>(null);
  readonly cameras = signal<Camera[]>([]);

  private colorsChart?: Chart;

  ngAfterViewInit(): void {
    if (!isPlatformBrowser(this.platformId)) {
      this.loading.set(false);
      return;
    }
    this.load();
  }

  ngOnDestroy(): void {
    this.colorsChart?.destroy();
  }

  private load(): void {
    this.loading.set(true);
    this.error.set('');
    this.info.set('');

    forkJoin({
      stats: this.api.getDashboardStats(),
      cameras: this.api.getCameras(),
    })
      .pipe(
        catchError(() => {
          this.error.set('Failed to load dashboard data.');
          return of({ stats: null, cameras: [] as Camera[] });
        })
      )
      .subscribe(({ stats, cameras }) => {
        this.loading.set(false);
        this.cameras.set(cameras);

        if (!stats) {
          return;
        }

        const totalColorEvents = Object.values(stats.colorStats || {}).reduce((a, b) => a + (b || 0), 0);
        if ((stats.totalPresent ?? 0) === 0 && totalColorEvents === 0) {
          this.info.set('No live records yet. Use Live Camera to generate attendance and color stats.');
        }

        this.stats.set(stats);
        this.renderChart(stats.colorStats);
      });
  }

  private renderChart(colorStats: Record<string, number>): void {
    const labels = Object.keys(colorStats);
    const values = Object.values(colorStats);

    if (!this.colorsChartRef?.nativeElement) {
      return;
    }

    this.colorsChart?.destroy();
    this.colorsChart = new Chart(this.colorsChartRef.nativeElement, {
      type: 'doughnut',
      data: {
        labels,
        datasets: [
          {
            label: 'Clothing Color Distribution',
            data: values,
            backgroundColor: ['#ef4444', '#3b82f6', '#22c55e', '#f59e0b', '#8b5cf6', '#14b8a6'],
            borderWidth: 0,
          },
        ],
      },
      options: {
        plugins: {
          legend: { labels: { color: '#cbd5e1' } },
        },
      },
    });
  }
}
