import { Routes } from '@angular/router';
import { HomeFormsComponent } from './pages/home-forms/home-forms.component';
import { FormBuilderComponent } from './pages/form-builder/form-builder.component';
import { ResultsDashboardComponent } from './pages/results-dashboard/results-dashboard.component';
import { PublicFormComponent } from './pages/public-form/public-form.component';

export const routes: Routes = [
  { path: '', component: HomeFormsComponent },
  { path: 'builder', component: FormBuilderComponent },
  { path: 'builder/:id', component: FormBuilderComponent },
  { path: 'builder/:id/results', component: ResultsDashboardComponent },
  { path: 'forms/:slug', component: PublicFormComponent },
  { path: '**', redirectTo: '' }
];
