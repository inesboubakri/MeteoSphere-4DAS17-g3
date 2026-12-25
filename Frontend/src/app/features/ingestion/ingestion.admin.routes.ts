import { Routes } from '@angular/router';
import { AdminIngestionDetails } from './admin/admin-ingestion-details/admin-ingestion-details';
import { AdminIngestionForm } from './admin/admin-ingestion-form/admin-ingestion-form';
import { AdminIngestionList } from './admin/admin-ingestion-list/admin-ingestion-list';

export const INGESTION_ADMIN_ROUTES: Routes = [
  { path: '', component: AdminIngestionList },
  { path: ':entity/nouveau', component: AdminIngestionForm },
  { path: ':entity/:id', component: AdminIngestionDetails },
  { path: ':entity/:id/modifier', component: AdminIngestionForm },
];
