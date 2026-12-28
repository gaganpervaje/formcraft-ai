import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormApiService } from '../../services/form-api.service';
import {
  BANNER_PRESETS,
  CARD_STYLE_OPTIONS,
  CardStyle,
  DEFAULT_THEME,
  FONT_OPTIONS,
  FormQuestion,
  FormTheme,
  GRADIENT_PRESETS,
  QUESTION_TYPE_META,
  QuestionType,
  THEME_PRESETS,
  ThemePresetDefinition,
  getCanvasBackgroundStyle,
  getFontCssFamily,
  isDarkCard,
  parseThemeJson
} from '../../models/form.models';

type StudioTab = 'ai' | 'design' | 'settings';

@Component({
  selector: 'app-form-builder',
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './form-builder.component.html'
})
export class FormBuilderComponent implements OnInit {
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly api = inject(FormApiService);

  readonly themePresets = THEME_PRESETS;
  readonly gradientPresets = GRADIENT_PRESETS;
  readonly bannerPresets = BANNER_PRESETS;
  readonly fontOptions = FONT_OPTIONS;
  readonly cardStyleOptions = CARD_STYLE_OPTIONS;
  readonly questionTypeMeta = QUESTION_TYPE_META;

  readonly solidSwatches = ['#f8fafc', '#eff6ff', '#fdf2f8', '#ecfdf5', '#fffbeb', '#09090b', '#1e1b4b', '#0f172a'];
  readonly accentSwatches = ['#2563eb', '#7c3aed', '#ec4899', '#059669', '#ea580c', '#0891b2', '#a855f7', '#0f172a'];

  readonly activeTab = signal<StudioTab>('ai');
  readonly formId = signal<number | null>(null);
  readonly slug = signal<string | null>(null);
  readonly loading = signal(false);
  readonly saving = signal(false);
  readonly aiGenerating = signal(false);
  readonly aiSuggesting = signal(false);
  readonly uploadingMedia = signal(false);

  readonly statusMessage = signal<string | null>(null);
  readonly errorMessage = signal<string | null>(null);
  readonly aiKeyMissing = signal(false);
  readonly copiedShare = signal(false);
  readonly selectedQuestionIdx = signal<number | null>(0);
  readonly dragSourceIdx = signal<number | null>(null);

  title = 'Untitled Studio Form';
  description = 'Tell respondents what this form is about and why their feedback matters.';
  collectEmail = true;
  aiPrompt = '';

  readonly theme = signal<FormTheme>({ ...DEFAULT_THEME });
  readonly questions = signal<FormQuestion[]>([
    this.createEmptyQuestion('SHORT_TEXT', 'Full Name', true),
    this.createEmptyQuestion('RATING_1_TO_5', 'Overall Experience Rating', true)
  ]);

  readonly darkCard = computed(() => isDarkCard(this.theme().cardColor));

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    const promptParam = this.route.snapshot.queryParamMap.get('prompt');

    if (idParam) {
      const parsedId = Number(idParam);
      if (!Number.isNaN(parsedId)) {
        this.loadExistingForm(parsedId);
        return;
      }
    }

    if (promptParam && promptParam.trim()) {
      this.aiPrompt = promptParam.trim();
      this.generateWithAi();
    }
  }

  private loadExistingForm(id: number): void {
    this.loading.set(true);
    this.api.getFormById(id).subscribe({
      next: (form) => {
        this.formId.set(form.id);
        this.slug.set(form.slug);
        this.title = form.title;
        this.description = form.description || '';
        this.collectEmail = form.collectEmail;
        this.theme.set(parseThemeJson(form.themeJson));
        this.questions.set(
          form.questions.map((q) => ({
            ...q,
            clientId: this.uid(),
            options: q.options ? [...q.options] : []
          }))
        );
        this.selectedQuestionIdx.set(form.questions.length > 0 ? 0 : null);
        this.loading.set(false);
      },
      error: () => {
        this.errorMessage.set('Could not load this form.');
        this.loading.set(false);
      }
    });
  }

  // --- AI Form Generator & Auto-Suggest ---

  generateWithAi(): void {
    const prompt = this.aiPrompt.trim();
    if (!prompt) {
      this.errorMessage.set('Enter a description of the form you want Gemini to build.');
      return;
    }

    this.aiGenerating.set(true);
    this.errorMessage.set(null);
    this.aiKeyMissing.set(false);

    this.api.generateFormWithAi(prompt).subscribe({
      next: (generated) => {
        this.title = generated.title;
        this.description = generated.description || '';
        this.questions.set(
          generated.questions.map((q, index) => ({
            ...q,
            clientId: this.uid(),
            orderIndex: index,
            options: q.options ? [...q.options] : [],
            justSuggested: true
          }))
        );
        this.selectedQuestionIdx.set(0);
        this.aiGenerating.set(false);
        this.flashStatus(`Generated ${generated.questions.length} questions using ${generated.model}.`);
      },
      error: (err) => {
        this.aiGenerating.set(false);
        if (err?.error?.code === 'GEMINI_API_KEY_MISSING') {
          this.aiKeyMissing.set(true);
        }
        this.errorMessage.set(err?.error?.message || 'AI form generation failed. Please try again.');
      }
    });
  }

  suggestMoreQuestions(): void {
    if (!this.title.trim()) {
      this.errorMessage.set('Add a form title before requesting AI question suggestions.');
      return;
    }

    this.aiSuggesting.set(true);
    this.errorMessage.set(null);
    this.aiKeyMissing.set(false);

    this.api.suggestQuestionsWithAi(this.title, this.description, this.questions()).subscribe({
      next: (res) => {
        const currentLen = this.questions().length;
        const appended: FormQuestion[] = res.questions.map((q, idx) => ({
          ...q,
          clientId: this.uid(),
          orderIndex: currentLen + idx,
          options: q.options ? [...q.options] : [],
          justSuggested: true
        }));
        this.questions.update((existing) => [...existing, ...appended]);
        this.selectedQuestionIdx.set(currentLen);
        this.aiSuggesting.set(false);
        this.flashStatus(`Appended ${appended.length} AI-suggested follow-up questions!`);
      },
      error: (err) => {
        this.aiSuggesting.set(false);
        if (err?.error?.code === 'GEMINI_API_KEY_MISSING') {
          this.aiKeyMissing.set(true);
        }
        this.errorMessage.set(err?.error?.message || 'Could not fetch AI follow-up suggestions.');
      }
    });
  }

  loadOfflineSampleTemplate(): void {
    const promptLower = this.aiPrompt.toLowerCase();
    if (promptLower.includes('feedback') || promptLower.includes('survey')) {
      this.title = 'Workshop & Event Experience Survey';
      this.description = 'Tell us what resonated and what we can make even better next time.';
      this.questions.set([
        this.createEmptyQuestion('RATING_1_TO_5', 'Overall Event Satisfaction', true),
        this.createEmptyQuestion('MCQ', 'Most Valuable Session', true, ['Keynote Demo', 'Hands-On Lab', 'Panel Q&A', 'Networking']),
        this.createEmptyQuestion('CHECKBOX', 'Topics for Future Sessions', false, ['Gemini AI Agents', 'Angular Craft', 'Spring Boot Scaling', 'Design Systems']),
        this.createEmptyQuestion('LONG_TEXT', 'Any highlights or suggestions for our organizers?', false)
      ]);
    } else {
      this.title = 'College Hackathon Team Registration';
      this.description = 'Register your builder squad, pick your challenge track, and tell us what you plan to ship.';
      this.questions.set([
        this.createEmptyQuestion('SHORT_TEXT', 'Full Name & University', true),
        this.createEmptyQuestion('DROPDOWN', 'Competition Track', true, ['AI & Agents', 'FinTech & Security', 'Climate Tech', 'Open Innovation']),
        this.createEmptyQuestion('MCQ', 'Experience Level', true, ['First-time Hacker', '1-3 Hackathons', 'Veteran (4+)']),
        this.createEmptyQuestion('CHECKBOX', 'Planned Tech Stack', true, ['Angular', 'Spring Boot', 'MySQL', 'Gemini AI API', 'Python']),
        this.createEmptyQuestion('RATING_1_TO_5', 'Confidence Shipping a Demo in 36 Hours', true),
        this.createEmptyQuestion('LONG_TEXT', 'Briefly describe your project concept', true)
      ]);
    }
    this.aiKeyMissing.set(false);
    this.errorMessage.set(null);
    this.flashStatus('Loaded local sample form structure into the editor.');
  }

  // --- Canva-Style Theme Controls ---

  applyPreset(preset: ThemePresetDefinition): void {
    this.theme.set({ ...preset.theme });
  }

  patchTheme(patch: Partial<FormTheme>): void {
    this.theme.update((current) => ({
      ...current,
      ...patch,
      preset: patch.preset ?? 'custom'
    }));
  }

  setCardContrastPreset(mode: 'light' | 'dark'): void {
    if (mode === 'dark') {
      this.patchTheme({
        cardColor: '#18181b',
        textColor: '#f8fafc',
        mutedTextColor: '#a1a1aa'
      });
    } else {
      this.patchTheme({
        cardColor: '#ffffff',
        textColor: '#0f172a',
        mutedTextColor: '#475569'
      });
    }
  }

  uploadImageFor(target: 'background' | 'banner', event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) {
      return;
    }
    this.uploadingMedia.set(true);
    this.errorMessage.set(null);

    this.api.uploadMedia(file).subscribe({
      next: (media) => {
        if (target === 'background') {
          this.patchTheme({ backgroundType: 'image', backgroundImageUrl: media.url });
        } else {
          this.patchTheme({ bannerUrl: media.url });
        }
        this.uploadingMedia.set(false);
        this.flashStatus(`Uploaded ${file.name} and applied live.`);
        input.value = '';
      },
      error: (err) => {
        this.uploadingMedia.set(false);
        this.errorMessage.set(err?.error?.message || 'Image upload failed.');
        input.value = '';
      }
    });
  }

  // --- Question Manipulation ---

  addQuestion(type: QuestionType = 'SHORT_TEXT'): void {
    const labelMap: Record<QuestionType, string> = {
      SHORT_TEXT: 'Untitled Short Answer',
      LONG_TEXT: 'Untitled Paragraph Question',
      MCQ: 'Multiple Choice Question',
      CHECKBOX: 'Select All That Apply',
      DROPDOWN: 'Choose One Option',
      RATING_1_TO_5: 'Rate Your Experience (1–5)',
      EMAIL: 'Contact Email Address'
    };
    const defaultOptions = this.supportsOptions(type) ? ['Option 1', 'Option 2', 'Option 3'] : [];
    const created = this.createEmptyQuestion(type, labelMap[type], false, defaultOptions);
    this.questions.update((list) => [...list, created]);
    this.selectedQuestionIdx.set(this.questions().length - 1);
  }

  duplicateQuestion(index: number, event: Event): void {
    event.stopPropagation();
    const list = this.questions();
    const source = list[index];
    if (!source) {
      return;
    }
    const copy: FormQuestion = {
      ...source,
      id: undefined,
      clientId: this.uid(),
      questionText: `${source.questionText} (Copy)`,
      options: [...source.options],
      justSuggested: false
    };
    const updated = [...list];
    updated.splice(index + 1, 0, copy);
    this.questions.set(updated);
    this.selectedQuestionIdx.set(index + 1);
  }

  removeQuestion(index: number, event: Event): void {
    event.stopPropagation();
    this.questions.update((list) => list.filter((_, i) => i !== index));
    const len = this.questions().length;
    if (len === 0) {
      this.selectedQuestionIdx.set(null);
    } else if ((this.selectedQuestionIdx() ?? 0) >= len) {
      this.selectedQuestionIdx.set(len - 1);
    }
  }

  moveQuestion(index: number, delta: number, event: Event): void {
    event.stopPropagation();
    const target = index + delta;
    this.reorderQuestions(index, target);
  }

  onDragStart(index: number): void {
    this.dragSourceIdx.set(index);
  }

  onDragOver(event: DragEvent): void {
    event.preventDefault();
  }

  onDrop(targetIndex: number): void {
    const sourceIndex = this.dragSourceIdx();
    this.dragSourceIdx.set(null);
    if (sourceIndex === null || sourceIndex === targetIndex) {
      return;
    }
    this.reorderQuestions(sourceIndex, targetIndex);
  }

  private reorderQuestions(fromIdx: number, toIdx: number): void {
    const list = [...this.questions()];
    if (fromIdx < 0 || toIdx < 0 || fromIdx >= list.length || toIdx >= list.length) {
      return;
    }
    const [moved] = list.splice(fromIdx, 1);
    list.splice(toIdx, 0, moved);
    this.questions.set(list);
    this.selectedQuestionIdx.set(toIdx);
  }

  onQuestionTypeChange(q: FormQuestion, newType: QuestionType): void {
    q.type = newType;
    if (this.supportsOptions(newType)) {
      if (!q.options || q.options.length === 0) {
        q.options = ['Option 1', 'Option 2', 'Option 3'];
      }
    } else {
      q.options = [];
    }
  }

  addOption(q: FormQuestion): void {
    q.options = [...(q.options || []), `Option ${(q.options?.length || 0) + 1}`];
  }

  removeOption(q: FormQuestion, optIdx: number): void {
    if ((q.options?.length || 0) <= 1) {
      return;
    }
    q.options = q.options.filter((_, idx) => idx !== optIdx);
  }

  trackByIndex(index: number): number {
    return index;
  }

  supportsOptions(type: QuestionType): boolean {
    return type === 'MCQ' || type === 'CHECKBOX' || type === 'DROPDOWN';
  }

  // --- Save & Share ---

  saveForm(openSlugAfter = false): void {
    if (!this.title.trim()) {
      this.errorMessage.set('Please enter a form title before saving.');
      return;
    }

    const sanitizedQuestions: FormQuestion[] = this.questions().map((q, idx) => ({
      id: q.id,
      questionText: q.questionText.trim() || `Question ${idx + 1}`,
      type: q.type,
      required: q.required,
      options: this.supportsOptions(q.type)
        ? q.options.map((o) => o.trim()).filter((o) => o.length > 0)
        : [],
      orderIndex: idx
    }));

    for (const q of sanitizedQuestions) {
      if (this.supportsOptions(q.type) && q.options.length === 0) {
        this.errorMessage.set(`Question "${q.questionText}" requires at least one non-empty option.`);
        return;
      }
    }

    this.saving.set(true);
    this.errorMessage.set(null);

    const payload = {
      title: this.title.trim(),
      description: this.description.trim(),
      collectEmail: this.collectEmail,
      themeJson: JSON.stringify(this.theme()),
      questions: sanitizedQuestions
    };

    const existingId = this.formId();
    const request$ = existingId
      ? this.api.updateForm(existingId, payload)
      : this.api.createForm(payload);

    request$.subscribe({
      next: (saved) => {
        this.saving.set(false);
        this.formId.set(saved.id);
        this.slug.set(saved.slug);
        this.questions.set(
          saved.questions.map((q) => ({
            ...q,
            clientId: this.uid(),
            options: q.options ? [...q.options] : []
          }))
        );
        this.flashStatus('Form saved to MySQL!');
        if (!existingId) {
          this.router.navigate(['/builder', saved.id], { replaceUrl: true });
        }
        if (openSlugAfter) {
          window.open(`/forms/${saved.slug}`, '_blank');
        }
      },
      error: (err) => {
        this.saving.set(false);
        this.errorMessage.set(err?.error?.message || 'Failed to save form.');
      }
    });
  }

  copyShareUrl(): void {
    const currentSlug = this.slug();
    if (!currentSlug) {
      this.flashStatus('Save the form first to generate its shareable link.');
      return;
    }
    const fullUrl = `${window.location.origin}/forms/${currentSlug}`;
    navigator.clipboard?.writeText(fullUrl);
    this.copiedShare.set(true);
    setTimeout(() => this.copiedShare.set(false), 2000);
  }

  // --- Live Styling Helpers ---

  canvasBackgroundStyle(): Record<string, string> {
    return getCanvasBackgroundStyle(this.theme());
  }

  canvasFontStyle(): Record<string, string> {
    return {
      fontFamily: getFontCssFamily(this.theme().fontFamily),
      color: this.theme().textColor
    };
  }

  cardClasses(style: CardStyle = this.theme().cardStyle): string {
    switch (style) {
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
    const glass = t.cardStyle === 'glass-soft';
    const dark = this.darkCard();
    return {
      backgroundColor: glass
        ? dark
          ? 'rgba(24, 24, 27, 0.84)'
          : 'rgba(255, 255, 255, 0.88)'
        : t.cardColor,
      color: t.textColor,
      borderColor: dark ? 'rgba(255,255,255,0.12)' : 'rgba(15, 23, 42, 0.08)'
    };
  }

  private createEmptyQuestion(
    type: QuestionType,
    questionText: string,
    required: boolean,
    options: string[] = []
  ): FormQuestion {
    return {
      clientId: this.uid(),
      questionText,
      type,
      required,
      options
    };
  }

  private flashStatus(message: string): void {
    this.statusMessage.set(message);
    setTimeout(() => {
      if (this.statusMessage() === message) {
        this.statusMessage.set(null);
      }
    }, 3800);
  }

  private uid(): string {
    return Math.random().toString(36).slice(2, 10);
  }
}
