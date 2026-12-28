import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormApiService } from '../../services/form-api.service';
import {
  AnswerInput,
  FormDetail,
  FormQuestion,
  FormTheme,
  getCanvasBackgroundStyle,
  getFontCssFamily,
  isDarkCard,
  parseThemeJson
} from '../../models/form.models';

@Component({
  selector: 'app-public-form',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './public-form.component.html'
})
export class PublicFormComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(FormApiService);

  readonly form = signal<FormDetail | null>(null);
  readonly loading = signal(true);
  readonly loadError = signal<string | null>(null);
  readonly submitting = signal(false);
  readonly submitted = signal(false);
  readonly submitError = signal<string | null>(null);
  readonly fieldErrors = signal<Record<string, string>>({});

  respondentEmail = '';
  singleAnswers: Record<number, string> = {};
  checkboxAnswers: Record<number, Record<string, boolean>> = {};
  hoverRating: Record<number, number> = {};

  readonly theme = computed<FormTheme>(() => parseThemeJson(this.form()?.themeJson));
  readonly darkSurface = computed(() => isDarkCard(this.theme().cardColor));

  ngOnInit(): void {
    const slug = this.route.snapshot.paramMap.get('slug');
    if (!slug) {
      this.loadError.set('Invalid form link.');
      this.loading.set(false);
      return;
    }
    this.fetchForm(slug);
  }

  private fetchForm(slug: string): void {
    this.loading.set(true);
    this.api.getFormBySlug(slug).subscribe({
      next: (data) => {
        this.form.set(data);
        this.initializeAnswerState(data.questions);
        this.loading.set(false);
      },
      error: () => {
        this.loadError.set('Form not found or unavailable.');
        this.loading.set(false);
      }
    });
  }

  private initializeAnswerState(questions: FormQuestion[]): void {
    this.singleAnswers = {};
    this.checkboxAnswers = {};
    for (const q of questions) {
      if (!q.id) {
        continue;
      }
      if (q.type === 'CHECKBOX') {
        const map: Record<string, boolean> = {};
        for (const opt of q.options || []) {
          map[opt] = false;
        }
        this.checkboxAnswers[q.id] = map;
      } else {
        this.singleAnswers[q.id] = '';
      }
    }
  }

  backgroundStyle(): Record<string, string> {
    return getCanvasBackgroundStyle(this.theme());
  }

  fontStyle(): Record<string, string> {
    return {
      fontFamily: getFontCssFamily(this.theme().fontFamily),
      color: this.theme().textColor
    };
  }

  cardClasses(): string {
    switch (this.theme().cardStyle) {
      case 'sharp-minimal':
        return 'rounded-md shadow-sm border';
      case 'glass-soft':
        return 'rounded-3xl shadow-xl backdrop-blur-xl border';
      case 'bordered-flat':
        return 'rounded-xl border-2 shadow-none';
      default:
        return 'rounded-3xl shadow-xl border';
    }
  }

  cardInlineStyle(): Record<string, string> {
    const t = this.theme();
    const isGlass = t.cardStyle === 'glass-soft';
    const dark = this.darkSurface();
    return {
      backgroundColor: isGlass
        ? dark
          ? 'rgba(24, 24, 27, 0.84)'
          : 'rgba(255, 255, 255, 0.88)'
        : t.cardColor,
      color: t.textColor,
      borderColor: dark ? 'rgba(255,255,255,0.12)' : 'rgba(15, 23, 42, 0.08)'
    };
  }

  inputClasses(): string {
    return this.darkSurface()
      ? 'bg-zinc-900/70 border-zinc-700 text-white placeholder-zinc-400 focus:border-purple-400'
      : 'bg-slate-50/70 border-slate-200 text-slate-900 placeholder-slate-400 focus:bg-white focus:border-blue-500';
  }

  setRating(questionId: number, star: number): void {
    this.singleAnswers[questionId] = String(star);
  }

  getRating(questionId: number): number {
    return Number(this.singleAnswers[questionId] || 0);
  }

  submit(): void {
    const current = this.form();
    if (!current) {
      return;
    }

    const errors: Record<string, string> = {};
    const email = this.respondentEmail.trim();
    const emailRegex = /^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;

    if (current.collectEmail) {
      if (!email) {
        errors['respondentEmail'] = 'Email address is required.';
      } else if (!emailRegex.test(email)) {
        errors['respondentEmail'] = 'Please enter a valid email address.';
      }
    } else if (email && !emailRegex.test(email)) {
      errors['respondentEmail'] = 'Please enter a valid email address.';
    }

    const answersPayload: AnswerInput[] = [];
    for (const q of current.questions) {
      if (!q.id) {
        continue;
      }
      if (q.type === 'CHECKBOX') {
        const selected = Object.entries(this.checkboxAnswers[q.id] || {})
          .filter(([, checked]) => checked)
          .map(([option]) => option);
        if (q.required && selected.length === 0) {
          errors[`question_${q.id}`] = 'Please select at least one option.';
        }
        answersPayload.push({ questionId: q.id, values: selected });
      } else {
        const val = (this.singleAnswers[q.id] || '').trim();
        if (q.required && !val) {
          errors[`question_${q.id}`] = 'This question is required.';
        } else if (val && q.type === 'EMAIL' && !emailRegex.test(val)) {
          errors[`question_${q.id}`] = 'Please enter a valid email address.';
        }
        answersPayload.push({ questionId: q.id, value: val });
      }
    }

    if (Object.keys(errors).length > 0) {
      this.fieldErrors.set(errors);
      this.submitError.set('Please complete all required fields highlighted below.');
      return;
    }

    this.fieldErrors.set({});
    this.submitError.set(null);
    this.submitting.set(true);

    this.api
      .submitResponse(current.id, {
        respondentEmail: email,
        answers: answersPayload
      })
      .subscribe({
        next: () => {
          this.submitting.set(false);
          this.submitted.set(true);
        },
        error: (err) => {
          this.submitting.set(false);
          const apiFieldErrors = err?.error?.fieldErrors;
          if (apiFieldErrors && typeof apiFieldErrors === 'object') {
            this.fieldErrors.set(apiFieldErrors);
          }
          this.submitError.set(err?.error?.message || 'Submission failed. Please review your answers.');
        }
      });
  }

  submitAnother(): void {
    const current = this.form();
    if (current) {
      this.respondentEmail = '';
      this.initializeAnswerState(current.questions);
    }
    this.fieldErrors.set({});
    this.submitError.set(null);
    this.submitted.set(false);
  }
}
