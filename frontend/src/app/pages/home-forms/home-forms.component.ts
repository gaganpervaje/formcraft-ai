import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { FormApiService } from '../../services/form-api.service';
import {
  FormSummary,
  FormTheme,
  getCanvasBackgroundStyle,
  parseThemeJson
} from '../../models/form.models';

@Component({
  selector: 'app-home-forms',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './home-forms.component.html'
})
export class HomeFormsComponent implements OnInit {
  private readonly api = inject(FormApiService);
  private readonly router = inject(Router);

  readonly forms = signal<FormSummary[]>([]);
  readonly loading = signal(true);
  readonly errorMessage = signal<string | null>(null);
  readonly copiedSlug = signal<string | null>(null);
  quickPrompt = '';

  ngOnInit(): void {
    this.loadForms();
  }

  loadForms(): void {
    this.loading.set(true);
    this.errorMessage.set(null);
    this.api.listForms().subscribe({
      next: (data) => {
        this.forms.set(data);
        this.loading.set(false);
      },
      error: () => {
        this.errorMessage.set(
          'Could not reach the Spring Boot backend API (/api). If you are viewing a static Vercel deployment, deploy /backend + MySQL (e.g. Railway or Cloud Run) and add an /api/* rewrite in frontend/vercel.json — or run the backend locally on port 8080.'
        );
        this.loading.set(false);
      }
    });
  }

  launchAiWithPrompt(): void {
    const prompt = this.quickPrompt.trim();
    if (!prompt) {
      this.router.navigate(['/builder']);
      return;
    }
    this.router.navigate(['/builder'], { queryParams: { prompt } });
  }

  themeOf(form: FormSummary): FormTheme {
    return parseThemeJson(form.themeJson);
  }

  previewBgStyle(form: FormSummary): Record<string, string> {
    const bg = getCanvasBackgroundStyle(this.themeOf(form));
    return {
      ...bg,
      backgroundAttachment: 'scroll'
    };
  }

  copyShareUrl(slug: string, event: Event): void {
    event.stopPropagation();
    const url = `${window.location.origin}/forms/${slug}`;
    navigator.clipboard?.writeText(url);
    this.copiedSlug.set(slug);
    setTimeout(() => {
      if (this.copiedSlug() === slug) {
        this.copiedSlug.set(null);
      }
    }, 2000);
  }

  deleteForm(form: FormSummary, event: Event): void {
    event.stopPropagation();
    if (!confirm(`Delete "${form.title}" and all ${form.responseCount} responses?`)) {
      return;
    }
    this.api.deleteForm(form.id).subscribe({
      next: () => {
        this.forms.update((items) => items.filter((item) => item.id !== form.id));
      },
      error: () => {
        this.errorMessage.set('Failed to delete form. Please try again.');
      }
    });
  }
}
