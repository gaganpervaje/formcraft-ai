import {
  AfterViewInit,
  Component,
  ElementRef,
  Input,
  OnChanges,
  OnDestroy,
  SimpleChanges,
  ViewChild
} from '@angular/core';
import Chart from 'chart.js/auto';

export type AnalyticsChartKind = 'bar' | 'doughnut' | 'horizontalBar';

@Component({
  selector: 'app-analytics-chart',
  standalone: true,
  template: `
    <div class="relative w-full" [style.height.px]="height">
      <canvas #canvas></canvas>
    </div>
  `
})
export class AnalyticsChartComponent implements AfterViewInit, OnChanges, OnDestroy {
  @ViewChild('canvas') canvasRef?: ElementRef<HTMLCanvasElement>;

  @Input({ required: true }) labels: string[] = [];
  @Input({ required: true }) values: number[] = [];
  @Input() kind: AnalyticsChartKind = 'bar';
  @Input() datasetLabel = 'Responses';
  @Input() height = 220;

  private chart: Chart | null = null;
  private viewReady = false;

  private readonly palette = [
    '#2563eb',
    '#7c3aed',
    '#06b6d4',
    '#ec4899',
    '#10b981',
    '#f59e0b',
    '#6366f1',
    '#ef4444'
  ];

  ngAfterViewInit(): void {
    this.viewReady = true;
    this.renderChart();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (this.viewReady && (changes['labels'] || changes['values'] || changes['kind'])) {
      this.renderChart();
    }
  }

  ngOnDestroy(): void {
    this.destroyChart();
  }

  private destroyChart(): void {
    if (this.chart) {
      this.chart.destroy();
      this.chart = null;
    }
  }

  private renderChart(): void {
    const canvas = this.canvasRef?.nativeElement;
    if (!canvas) {
      return;
    }
    this.destroyChart();

    const isDoughnut = this.kind === 'doughnut';
    const isHorizontal = this.kind === 'horizontalBar';
    const colors = this.labels.map((_, idx) => this.palette[idx % this.palette.length]);

    this.chart = new Chart(canvas, {
      type: isDoughnut ? 'doughnut' : 'bar',
      data: {
        labels: this.labels,
        datasets: [
          {
            label: this.datasetLabel,
            data: this.values,
            backgroundColor: colors,
            borderRadius: isDoughnut ? 0 : 8,
            borderWidth: isDoughnut ? 2 : 0,
            borderColor: '#ffffff'
          }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        indexAxis: isHorizontal ? 'y' : 'x',
        plugins: {
          legend: {
            display: isDoughnut,
            position: 'bottom',
            labels: {
              boxWidth: 12,
              padding: 14,
              font: { family: 'Inter', size: 11 }
            }
          }
        },
        scales: isDoughnut
          ? undefined
          : {
              x: {
                beginAtZero: true,
                grid: { display: isHorizontal, color: '#f1f5f9' },
                ticks: { precision: 0, font: { family: 'Inter', size: 11 } }
              },
              y: {
                beginAtZero: true,
                grid: { display: !isHorizontal, color: '#f1f5f9' },
                ticks: { precision: 0, font: { family: 'Inter', size: 11 } }
              }
            }
      }
    });
  }
}
