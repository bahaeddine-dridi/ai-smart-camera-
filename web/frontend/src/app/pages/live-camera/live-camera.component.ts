import { CommonModule } from '@angular/common';
import {
  Component,
  ElementRef,
  OnDestroy,
  ViewChild,
  computed,
  inject,
  signal,
} from '@angular/core';
import { FormsModule } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { interval, Subscription, switchMap } from 'rxjs';
import { ApiService } from '../../core/services/api.service';
import { LiveAnalysisResponse } from '../../core/models/api.models';

@Component({
  selector: 'app-live-camera',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './live-camera.component.html',
  styleUrl: './live-camera.component.scss',
})
export class LiveCameraComponent implements OnDestroy {
  private readonly api = inject(ApiService);

  @ViewChild('videoElement') videoElement!: ElementRef<HTMLVideoElement>;
  @ViewChild('canvasElement') canvasElement!: ElementRef<HTMLCanvasElement>;

  readonly isCameraOn = signal(false);
  readonly isAnalyzing = signal(false);
  readonly cameraId = signal('cam-live-1');
  readonly employeeIdToRegister = signal('employee_1');
  readonly error = signal('');
  readonly info = signal('');
  readonly result = signal<LiveAnalysisResponse | null>(null);

  readonly confidencePercent = computed(() =>
    Math.round((this.result()?.confidence ?? 0) * 100)
  );

  private mediaStream: MediaStream | null = null;
  private pollingSub: Subscription | null = null;

  async startCamera(): Promise<void> {
    this.error.set('');
    this.info.set('');

    try {
      this.mediaStream = await navigator.mediaDevices.getUserMedia({
        video: { width: 1280, height: 720, facingMode: 'user' },
        audio: false,
      });
      const video = this.videoElement.nativeElement;
      video.srcObject = this.mediaStream;
      await video.play();
      this.isCameraOn.set(true);
    } catch {
      this.error.set('Could not access webcam. Please grant camera permissions.');
    }
  }

  stopCamera(): void {
    this.stopAnalysis();
    if (this.mediaStream) {
      this.mediaStream.getTracks().forEach((track) => track.stop());
      this.mediaStream = null;
    }
    this.isCameraOn.set(false);
  }

  startAnalysis(): void {
    if (!this.isCameraOn()) {
      this.error.set('Please start the camera first.');
      return;
    }

    this.error.set('');
    this.isAnalyzing.set(true);

    this.pollingSub?.unsubscribe();
    this.pollingSub = interval(1200)
      .pipe(switchMap(() => this.api.analyzeLive(this.buildPayload())))
      .subscribe({
        next: (response) => this.result.set(response),
        error: () => {
          this.error.set('Live analysis failed. Check backend and AI services.');
          this.stopAnalysis();
        },
      });
  }

  stopAnalysis(): void {
    this.pollingSub?.unsubscribe();
    this.pollingSub = null;
    this.isAnalyzing.set(false);
  }

  analyzeOnce(): void {
    if (!this.isCameraOn()) {
      this.error.set('Please start the camera first.');
      return;
    }

    this.api.analyzeLive(this.buildPayload()).subscribe({
      next: (response) => {
        this.error.set('');
        this.info.set('Frame analyzed successfully.');
        this.result.set(response);
      },
      error: () => {
        this.error.set('Single frame analysis failed.');
      },
    });
  }

  registerCurrentFace(): void {
    if (!this.isCameraOn()) {
      this.error.set('Please start the camera first.');
      return;
    }

    const employeeId = this.employeeIdToRegister().trim();
    if (!employeeId) {
      this.error.set('Please enter an employee ID (example: employee_1).');
      return;
    }

    this.api
      .registerFace({
        employeeId,
        cameraId: this.cameraId(),
        timestamp: new Date().toISOString(),
        imageBase64: this.buildPayload().imageBase64,
      })
      .subscribe({
        next: (response) => {
          this.error.set('');
          this.info.set(`Face registered for ${response.employeeId}.`);
        },
        error: (err: HttpErrorResponse) => {
          const backendMessage = err.error?.message ?? err.error?.detail;
          this.error.set(
            backendMessage || 'Face registration failed. Keep only one face visible and try again.'
          );
        },
      });
  }

  private buildPayload() {
    const video = this.videoElement.nativeElement;
    const canvas = this.canvasElement.nativeElement;
    const context = canvas.getContext('2d');

    if (!context) {
      throw new Error('Canvas context unavailable');
    }

    canvas.width = video.videoWidth || 640;
    canvas.height = video.videoHeight || 480;
    context.drawImage(video, 0, 0, canvas.width, canvas.height);

    return {
      cameraId: this.cameraId(),
      timestamp: new Date().toISOString(),
      imageBase64: canvas.toDataURL('image/jpeg', 0.85),
    };
  }

  ngOnDestroy(): void {
    this.stopCamera();
  }
}
