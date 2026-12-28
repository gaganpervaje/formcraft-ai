import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  AiGeneratedForm,
  AiSuggestedQuestions,
  FormAnalytics,
  FormDetail,
  FormQuestion,
  FormSummary,
  GoogleFormsExportPreview,
  SaveFormPayload,
  SubmissionSummary,
  SubmitResponsePayload,
  UploadedMedia
} from '../models/form.models';

@Injectable({
  providedIn: 'root'
})
export class FormApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api';

  listForms(): Observable<FormSummary[]> {
    return this.http.get<FormSummary[]>(`${this.baseUrl}/forms`);
  }

  getFormById(id: number): Observable<FormDetail> {
    return this.http.get<FormDetail>(`${this.baseUrl}/forms/${id}`);
  }

  getFormBySlug(slug: string): Observable<FormDetail> {
    return this.http.get<FormDetail>(`${this.baseUrl}/forms/slug/${encodeURIComponent(slug)}`);
  }

  createForm(payload: SaveFormPayload): Observable<FormDetail> {
    return this.http.post<FormDetail>(`${this.baseUrl}/forms`, payload);
  }

  updateForm(id: number, payload: SaveFormPayload): Observable<FormDetail> {
    return this.http.put<FormDetail>(`${this.baseUrl}/forms/${id}`, payload);
  }

  deleteForm(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/forms/${id}`);
  }

  generateFormWithAi(prompt: string): Observable<AiGeneratedForm> {
    return this.http.post<AiGeneratedForm>(`${this.baseUrl}/ai/generate-form`, { prompt });
  }

  suggestQuestionsWithAi(
    title: string,
    description: string,
    existingQuestions: FormQuestion[]
  ): Observable<AiSuggestedQuestions> {
    return this.http.post<AiSuggestedQuestions>(`${this.baseUrl}/ai/suggest-questions`, {
      title,
      description,
      existingQuestions: existingQuestions.map((q) => ({
        questionText: q.questionText,
        type: q.type
      }))
    });
  }

  submitResponse(formId: number, payload: SubmitResponsePayload): Observable<SubmissionSummary> {
    return this.http.post<SubmissionSummary>(`${this.baseUrl}/forms/${formId}/responses`, payload);
  }

  listResponses(formId: number, search = ''): Observable<SubmissionSummary[]> {
    let params = new HttpParams();
    if (search.trim()) {
      params = params.set('search', search.trim());
    }
    return this.http.get<SubmissionSummary[]>(`${this.baseUrl}/forms/${formId}/responses`, { params });
  }

  getAnalytics(formId: number): Observable<FormAnalytics> {
    return this.http.get<FormAnalytics>(`${this.baseUrl}/forms/${formId}/analytics`);
  }

  downloadCsvExport(formId: number): Observable<Blob> {
    return this.http.get(`${this.baseUrl}/forms/${formId}/responses/export`, {
      responseType: 'blob'
    });
  }

  previewGoogleFormsExport(formId: number): Observable<GoogleFormsExportPreview> {
    return this.http.post<GoogleFormsExportPreview>(
      `${this.baseUrl}/forms/${formId}/export/google-forms`,
      {}
    );
  }

  uploadMedia(file: File): Observable<UploadedMedia> {
    const formData = new FormData();
    formData.append('file', file);
    return this.http.post<UploadedMedia>(`${this.baseUrl}/media/upload`, formData);
  }
}
