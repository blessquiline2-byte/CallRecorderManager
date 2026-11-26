import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';

export const routes: Routes = [
  {
    path: 'login',
    loadComponent: () => import('./features/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: '',
    loadComponent: () => import('./layout/authenticated-layout.component')
      .then(m => m.AuthenticatedLayoutComponent),
    canActivate: [authGuard],
    canActivateChild: [authGuard],
    children: [
      {
        path: 'recordings',
        loadComponent: () => import('./features/recordings/recordings.component')
          .then(m => m.RecordingsComponent)
      },
      {
        path: 'recordings/:id',
        loadComponent: () => import('./features/recording-detail/recording-detail.component')
          .then(m => m.RecordingDetailComponent)
      },
      {
        path: '',
        redirectTo: 'recordings',
        pathMatch: 'full'
      }
    ]
  },
  {
    path: '**',
    redirectTo: 'login'
  }
];
