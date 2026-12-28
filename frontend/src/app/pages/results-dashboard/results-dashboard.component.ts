import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormApiService } from '../../services/form-api.service';
import {
  FormAnalytics,
  GoogleFormsExportPreview,
  QuestionBreakdown,
  SubmissionSummary
} from '../../models/form.models';
import { AnalyticsChartComponent } from '../../components/analytics-chart/analytics-chart.component';

type ResultsTab = 'summary' | 'emails';

@Component({
  selector: 'app-results-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, AnalyticsChartComponent],
  templateUrl: './results-dashboard.component.html'
})
export class ResultsDashboardComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(FormApiService);

  readonly formId = signal<number>(0);
  readonly analytics = signal<FormAnalytics | null>(null);
  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly activeTab = signal<ResultsTab>('summary');

  readonly searchQuery = signal('');
  readonly selectedSubmission = signal<SubmissionSummary | null>(null);
  readonly exportingCsv = signal(false);
  readonly googleExportPreview = signal<GoogleFormsExportPreview | null>(null);
  readonly loadingGoogleStub = signal(false);
  readonly copiedLink = signal(false);

  readonly timelineLabels = computed(() =>
    (this.analytics()?.submissionsByDate ?? []).map((item) => item.date)
  );
  readonly timelineValues = computed(() =>
    (this.analytics()?.submissionsByDate ?? []).map((item) => item.count)
  );

  readonly completionQuestionLabels = computed(() =>
    (this.analytics()?.questionBreakdowns ?? []).map((q, idx) => `Q${idx + 1}`)
  );
  readonly completionQuestionRates = computed(() =>
    (this.analytics()?.questionBreakdowns ?? []).map((q) => q.responseRate)
  );

  readonly filteredRespondents = computed(() => {
    const all = this.analytics()?.respondentSummaries ?? [];
    const q = this.searchQuery().trim().toLowerCase();
    if (!q) {
      return all;
    }
    return all.filter((sub) => {
      if (sub.respondentEmail.toLowerCase().includes(q)) {
        return true;
      }
      return sub.answers.some((ans) => (ans.answerValue || '').toLowerCase().includes(q));
    });
  });

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!id || Number.isNaN(id)) {
      this.errorMessage.set('Invalid form ID.');
      this.loading.set(false);
      return;
    }
    this.formId.set(id);
    this.loadAnalytics();
  }

  loadAnalytics(): void {
    this.loading.set(true);
    this.errorMessage.set(null);
    this.api.getAnalytics(this.formId()).subscribe({
      next: (data) => {
        this.analytics.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.errorMessage.set('Failed to load analytics for this form.');
        this.loading.set(false);
      }
    });
  }

  optionLabels(breakdown: QuestionBreakdown): string[] {
    return breakdown.optionCounts.map((o) =>
      breakdown.type === 'RATING_1_TO_5' ? `${o.option} ★` : o.option
    );
  }

  optionValues(breakdown: QuestionBreakdown): number[] {
    return breakdown.optionCounts.map((o) => o.count);
  }

  isChoiceOrRating(breakdown: QuestionBreakdown): boolean {
    return (
      breakdown.type === 'MCQ' ||
      breakdown.type === 'DROPDOWN' ||
      breakdown.type === 'CHECKBOX' ||
      breakdown.type === 'RATING_1_TO_5'
    );
  }

  chartKindFor(breakdown: QuestionBreakdown): 'doughnut' | 'bar' | 'horizontalBar' {
    if (breakdown.type === 'MCQ' || breakdown.type === 'DROPDOWN') {
      return 'doughnut';
    }
    if (breakdown.type === 'CHECKBOX') {
      return 'horizontalBar';
    }
    return 'bar';
  }

  openRespondentDrawer(submission: SubmissionSummary): void {
    this.selectedSubmission.set(submission);
  }

  closeDrawer(): void {
    this.selectedSubmission.set(null);
  }

  navigateDrawer(delta: number): void {
    const current = this.selectedSubmission();
    const list = this.filteredRespondents();
    if (!current || list.length === 0) {
      return;
    }
    const idx = list.findIndex((item) => item.id === current.id);
    if (idx === -1) {
      return;
    }
    const nextIdx = idx + delta;
    if (nextIdx >= 0 && nextIdx < list.length) {
      this.selectedSubmission.set(list[nextIdx]);
    }
  }

  exportCsv(): void {
    const current = this.analytics();
    if (!current) {
      return;
    }
    this.exportingCsv.set(true);
    this.api.downloadCsvExport(current.formId).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const anchor = document.createElement('a');
        anchor.href = url;
        anchor.download = `${current.slug}-responses.csv`;
        anchor.click();
        URL.revokeObjectURL(url);
        this.exportingCsv.set(false);
      },
      error: () => {
        this.errorMessage.set('Could not export CSV responses.');
        this.exportingCsv.set(false);
      }
    });
  }

  exportGoogleFormsStub(): void {
    const current = this.analytics();
    if (!current) {
      return;
    }
    this.loadingGoogleStub.set(true);
    this.api.previewGoogleFormsExport(current.formId).subscribe({
      next: (preview) => {
        this.googleExportPreview.set(preview);
        this.loadingGoogleStub.set(false);
      },
      error: () => {
        this.errorMessage.set('Failed to generate Google Forms API stub preview.');
        this.loadingGoogleStub.set(false);
      }
    });
  }

  copyShareUrl(): void {
    const slug = this.analytics()?.slug;
    if (!slug) {
      return;
    }
    navigator.clipboard?.writeText(`${window.location.origin}/forms/${slug}`);
    this.copiedLink.set(true);
    setTimeout(() => this.copiedLink.set(false), 2000);
  }
}
