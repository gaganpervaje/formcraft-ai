export type QuestionType =
  | 'SHORT_TEXT'
  | 'LONG_TEXT'
  | 'MCQ'
  | 'CHECKBOX'
  | 'DROPDOWN'
  | 'RATING_1_TO_5'
  | 'EMAIL';

export type BackgroundType = 'solid' | 'gradient' | 'image';
export type CardStyle = 'rounded-elevated' | 'sharp-minimal' | 'glass-soft' | 'bordered-flat';
export type FontFamilyOption = 'Inter' | 'Poppins' | 'Playfair Display' | 'Roboto Mono';

export interface FormTheme {
  preset: string;
  backgroundType: BackgroundType;
  backgroundColor: string;
  backgroundGradient: string;
  backgroundImageUrl: string;
  cardColor: string;
  textColor: string;
  mutedTextColor: string;
  accentColor: string;
  fontFamily: FontFamilyOption;
  cardStyle: CardStyle;
  bannerUrl: string;
  bannerOverlayOpacity: number;
}

export interface FormQuestion {
  id?: number;
  clientId?: string;
  questionText: string;
  type: QuestionType;
  required: boolean;
  options: string[];
  orderIndex?: number;
  justSuggested?: boolean;
}

export interface FormSummary {
  id: number;
  slug: string;
  title: string;
  description: string | null;
  collectEmail: boolean;
  themeJson: string;
  questionCount: number;
  responseCount: number;
  createdAt: string;
}

export interface FormDetail {
  id: number;
  slug: string;
  title: string;
  description: string | null;
  collectEmail: boolean;
  themeJson: string;
  createdAt: string;
  questions: FormQuestion[];
}

export interface SaveFormPayload {
  title: string;
  description: string;
  collectEmail: boolean;
  themeJson: string;
  questions: FormQuestion[];
}

export interface AiGeneratedForm {
  title: string;
  description: string;
  questions: FormQuestion[];
  model: string;
}

export interface AiSuggestedQuestions {
  questions: FormQuestion[];
  model: string;
}

export interface AnswerInput {
  questionId: number;
  value?: string;
  values?: string[];
}

export interface SubmitResponsePayload {
  respondentEmail: string;
  answers: AnswerInput[];
}

export interface AnswerDetail {
  questionId: number;
  questionText: string;
  questionType: QuestionType;
  orderIndex: number;
  answerValue: string;
  selectedValues: string[];
}

export interface SubmissionSummary {
  id: number;
  formId: number;
  respondentEmail: string;
  submittedAt: string;
  answeredCount: number;
  totalQuestions: number;
  answers: AnswerDetail[];
}

export interface DailyCount {
  date: string;
  count: number;
}

export interface OptionCount {
  option: string;
  count: number;
  percentage: number;
}

export interface TextAnswerItem {
  submissionId: number;
  respondentEmail: string;
  answerValue: string;
  submittedAt: string;
}

export interface QuestionBreakdown {
  questionId: number;
  questionText: string;
  type: QuestionType;
  orderIndex: number;
  totalAnswered: number;
  responseRate: number;
  averageRating: number | null;
  optionCounts: OptionCount[];
  textResponses: TextAnswerItem[];
}

export interface FormAnalytics {
  formId: number;
  formTitle: string;
  slug: string;
  collectEmail: boolean;
  totalResponses: number;
  averageCompletionRate: number;
  submissionsByDate: DailyCount[];
  questionBreakdowns: QuestionBreakdown[];
  respondentSummaries: SubmissionSummary[];
}

export interface GoogleFormsExportPreview {
  supported: boolean;
  status: string;
  message: string;
  googleFormsPayload: Record<string, unknown>;
}

export interface UploadedMedia {
  filename: string;
  url: string;
  contentType: string;
  size: number;
}

export interface ThemePresetDefinition {
  id: string;
  label: string;
  badgeColor: string;
  theme: FormTheme;
}

export const QUESTION_TYPE_META: { type: QuestionType; label: string; shortLabel: string; hasOptions: boolean }[] = [
  { type: 'SHORT_TEXT', label: 'Short Answer', shortLabel: 'Short Text', hasOptions: false },
  { type: 'LONG_TEXT', label: 'Paragraph / Long Text', shortLabel: 'Long Text', hasOptions: false },
  { type: 'MCQ', label: 'Multiple Choice (Single)', shortLabel: 'MCQ', hasOptions: true },
  { type: 'CHECKBOX', label: 'Checkboxes (Multi-Select)', shortLabel: 'Checkboxes', hasOptions: true },
  { type: 'DROPDOWN', label: 'Dropdown Select', shortLabel: 'Dropdown', hasOptions: true },
  { type: 'RATING_1_TO_5', label: '1 to 5 Star Rating', shortLabel: 'Rating 1–5', hasOptions: false },
  { type: 'EMAIL', label: 'Email Address', shortLabel: 'Email', hasOptions: false }
];

export const FONT_OPTIONS: { value: FontFamilyOption; label: string; previewClass: string }[] = [
  { value: 'Inter', label: 'Inter — Clean Modern Sans', previewClass: 'font-sans' },
  { value: 'Poppins', label: 'Poppins — Geometric Studio', previewClass: 'font-poppins' },
  { value: 'Playfair Display', label: 'Playfair Display — Editorial Serif', previewClass: 'font-serif' },
  { value: 'Roboto Mono', label: 'Roboto Mono — Technical Mono', previewClass: 'font-mono' }
];

export const CARD_STYLE_OPTIONS: { value: CardStyle; label: string; description: string }[] = [
  { value: 'rounded-elevated', label: 'Rounded Soft', description: '20px radius + plush shadow' },
  { value: 'sharp-minimal', label: 'Sharp Editorial', description: 'Crisp 4px corners + clean border' },
  { value: 'glass-soft', label: 'Frosted Glass', description: 'Translucent blur over backdrop' },
  { value: 'bordered-flat', label: 'Outlined Flat', description: '12px radius + crisp 2px border' }
];

export const GRADIENT_PRESETS: { name: string; value: string }[] = [
  { name: 'Deep Ocean', value: 'linear-gradient(135deg, #0f172a 0%, #1e3a8a 48%, #0284c7 100%)' },
  { name: 'Sunset Studio', value: 'linear-gradient(135deg, #ff6b6b 0%, #f06595 50%, #845ef7 100%)' },
  { name: 'Soft Pastel Dawn', value: 'linear-gradient(135deg, #fdf2f8 0%, #ede9fe 50%, #e0f2fe 100%)' },
  { name: 'Emerald Mint', value: 'linear-gradient(135deg, #064e3b 0%, #059669 50%, #34d399 100%)' },
  { name: 'Midnight Velvet', value: 'linear-gradient(135deg, #09090b 0%, #1e1b4b 55%, #4c1d95 100%)' },
  { name: 'Warm Cream Gold', value: 'linear-gradient(135deg, #fffbeb 0%, #fef3c7 50%, #fde68a 100%)' }
];

export const BANNER_PRESETS: { name: string; url: string }[] = [
  {
    name: 'Ocean Waves',
    url: "data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 1200 320'><defs><linearGradient id='g' x1='0' y1='0' x2='1' y2='1'><stop offset='0%25' stop-color='%230f172a'/><stop offset='50%25' stop-color='%232563eb'/><stop offset='100%25' stop-color='%2306b6d4'/></linearGradient></defs><rect width='1200' height='320' fill='url(%23g)'/><circle cx='180' cy='90' r='140' fill='%23ffffff' fill-opacity='0.09'/><circle cx='1030' cy='250' r='190' fill='%2338bdf8' fill-opacity='0.18'/><path d='M0 260 Q 350 180 720 240 T 1200 200 L 1200 320 L 0 320 Z' fill='%23ffffff' fill-opacity='0.12'/></svg>"
  },
  {
    name: 'Creator Mesh',
    url: "data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 1200 320'><defs><linearGradient id='m' x1='0' y1='0' x2='1' y2='1'><stop offset='0%25' stop-color='%23ec4899'/><stop offset='50%25' stop-color='%238b5cf6'/><stop offset='100%25' stop-color='%23f59e0b'/></linearGradient></defs><rect width='1200' height='320' fill='url(%23m)'/><circle cx='280' cy='220' r='170' fill='%23ffffff' fill-opacity='0.16'/><circle cx='920' cy='70' r='130' fill='%23fef08a' fill-opacity='0.22'/></svg>"
  },
  {
    name: 'Botanical Pastel',
    url: "data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 1200 320'><defs><linearGradient id='b' x1='0' y1='0' x2='1' y2='1'><stop offset='0%25' stop-color='%23fce7f3'/><stop offset='50%25' stop-color='%23ede9fe'/><stop offset='100%25' stop-color='%23dcfce7'/></linearGradient></defs><rect width='1200' height='320' fill='url(%23b)'/><circle cx='220' cy='160' r='130' fill='%23c084fc' fill-opacity='0.18'/><circle cx='960' cy='150' r='160' fill='%2334d399' fill-opacity='0.18'/></svg>"
  },
  {
    name: 'Minimal Grid',
    url: "data:image/svg+xml;utf8,<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 1200 320'><rect width='1200' height='320' fill='%2318181b'/><path d='M0 80 H1200 M0 160 H1200 M0 240 H1200 M150 0 V320 M300 0 V320 M450 0 V320 M600 0 V320 M750 0 V320 M900 0 V320 M1050 0 V320' stroke='%23ffffff' stroke-opacity='0.09' stroke-width='1.5'/><circle cx='600' cy='160' r='120' fill='%23a855f7' fill-opacity='0.24'/></svg>"
  }
];

export const THEME_PRESETS: ThemePresetDefinition[] = [
  {
    id: 'ocean-gradient',
    label: 'Ocean Gradient',
    badgeColor: '#2563eb',
    theme: {
      preset: 'ocean-gradient',
      backgroundType: 'gradient',
      backgroundColor: '#eff6ff',
      backgroundGradient: 'linear-gradient(135deg, #0f172a 0%, #1e3a8a 48%, #0284c7 100%)',
      backgroundImageUrl: '',
      cardColor: '#ffffff',
      textColor: '#0f172a',
      mutedTextColor: '#475569',
      accentColor: '#2563eb',
      fontFamily: 'Poppins',
      cardStyle: 'rounded-elevated',
      bannerUrl: BANNER_PRESETS[0].url,
      bannerOverlayOpacity: 0.28
    }
  },
  {
    id: 'minimal-dark',
    label: 'Minimal Dark',
    badgeColor: '#a855f7',
    theme: {
      preset: 'minimal-dark',
      backgroundType: 'solid',
      backgroundColor: '#09090b',
      backgroundGradient: 'linear-gradient(135deg, #09090b 0%, #18181b 100%)',
      backgroundImageUrl: '',
      cardColor: '#18181b',
      textColor: '#f8fafc',
      mutedTextColor: '#a1a1aa',
      accentColor: '#a855f7',
      fontFamily: 'Inter',
      cardStyle: 'bordered-flat',
      bannerUrl: BANNER_PRESETS[3].url,
      bannerOverlayOpacity: 0.2
    }
  },
  {
    id: 'pastel-academic',
    label: 'Pastel Academic',
    badgeColor: '#7c3aed',
    theme: {
      preset: 'pastel-academic',
      backgroundType: 'gradient',
      backgroundColor: '#fdf2f8',
      backgroundGradient: 'linear-gradient(135deg, #fdf2f8 0%, #ede9fe 50%, #e0f2fe 100%)',
      backgroundImageUrl: '',
      cardColor: '#ffffff',
      textColor: '#1e1b4b',
      mutedTextColor: '#6b7280',
      accentColor: '#7c3aed',
      fontFamily: 'Playfair Display',
      cardStyle: 'rounded-elevated',
      bannerUrl: BANNER_PRESETS[2].url,
      bannerOverlayOpacity: 0.12
    }
  },
  {
    id: 'vibrant-creator',
    label: 'Vibrant Creator',
    badgeColor: '#ec4899',
    theme: {
      preset: 'vibrant-creator',
      backgroundType: 'gradient',
      backgroundColor: '#fff1f2',
      backgroundGradient: 'linear-gradient(135deg, #ff6b6b 0%, #f06595 50%, #845ef7 100%)',
      backgroundImageUrl: '',
      cardColor: '#ffffff',
      textColor: '#18181b',
      mutedTextColor: '#52525b',
      accentColor: '#ec4899',
      fontFamily: 'Poppins',
      cardStyle: 'glass-soft',
      bannerUrl: BANNER_PRESETS[1].url,
      bannerOverlayOpacity: 0.22
    }
  },
  {
    id: 'classic-white',
    label: 'Classic White',
    badgeColor: '#4f46e5',
    theme: {
      preset: 'classic-white',
      backgroundType: 'solid',
      backgroundColor: '#f1f5f9',
      backgroundGradient: 'linear-gradient(135deg, #f8fafc 0%, #e2e8f0 100%)',
      backgroundImageUrl: '',
      cardColor: '#ffffff',
      textColor: '#0f172a',
      mutedTextColor: '#64748b',
      accentColor: '#4f46e5',
      fontFamily: 'Inter',
      cardStyle: 'sharp-minimal',
      bannerUrl: '',
      bannerOverlayOpacity: 0.25
    }
  }
];

export const DEFAULT_THEME: FormTheme = { ...THEME_PRESETS[0].theme };

export function parseThemeJson(raw: string | null | undefined): FormTheme {
  if (!raw) {
    return { ...DEFAULT_THEME };
  }
  try {
    const parsed = JSON.parse(raw) as Partial<FormTheme>;
    return {
      ...DEFAULT_THEME,
      ...parsed,
      bannerOverlayOpacity:
        typeof parsed.bannerOverlayOpacity === 'number'
          ? Math.min(0.85, Math.max(0, parsed.bannerOverlayOpacity))
          : DEFAULT_THEME.bannerOverlayOpacity
    };
  } catch {
    return { ...DEFAULT_THEME };
  }
}

export function getCanvasBackgroundStyle(theme: FormTheme): Record<string, string> {
  if (theme.backgroundType === 'image' && theme.backgroundImageUrl.trim()) {
    return {
      backgroundImage: `url("${theme.backgroundImageUrl.trim()}")`,
      backgroundSize: 'cover',
      backgroundPosition: 'center',
      backgroundAttachment: 'fixed'
    };
  }
  if (theme.backgroundType === 'gradient' && theme.backgroundGradient.trim()) {
    return {
      background: theme.backgroundGradient.trim()
    };
  }
  return {
    backgroundColor: theme.backgroundColor || '#f1f5f9'
  };
}

export function getFontCssFamily(font: FontFamilyOption): string {
  switch (font) {
    case 'Poppins':
      return "'Poppins', system-ui, sans-serif";
    case 'Playfair Display':
      return "'Playfair Display', Georgia, serif";
    case 'Roboto Mono':
      return "'Roboto Mono', monospace";
    default:
      return "'Inter', system-ui, sans-serif";
  }
}

export function isDarkCard(cardColor: string): boolean {
  const hex = cardColor.replace('#', '');
  if (hex.length !== 6) {
    return false;
  }
  const r = parseInt(hex.substring(0, 2), 16);
  const g = parseInt(hex.substring(2, 4), 16);
  const b = parseInt(hex.substring(4, 6), 16);
  const luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255;
  return luminance < 0.45;
}
