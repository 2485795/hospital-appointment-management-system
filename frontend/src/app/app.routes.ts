import { Routes } from '@angular/router';
import { authGuard } from './core/auth/auth.guard';
import { roleGuard } from './core/auth/role.guard';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    loadComponent: () => import('./features/home/home.component').then(m => m.HomeComponent)
  },

  {
    path: 'login',
    loadComponent: () => import('./features/auth/login/login.component').then(m => m.LoginComponent)
  },
  {
    path: 'register',
    loadComponent: () => import('./features/auth/register/register.component').then(m => m.RegisterComponent)
  },
  {
    path: 'forgot-password',
    loadComponent: () => import('./features/auth/forgot-password/forgot-password.component').then(m => m.ForgotPasswordComponent)
  },

  {
    path: 'patient',
    canActivate: [authGuard, roleGuard(['PATIENT'])],
    loadComponent: () => import('./shared/layout/shell.component').then(m => m.ShellComponent),
    data: { theme: 'patient' },
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard',       loadComponent: () => import('./features/patient/dashboard/dashboard.component').then(m => m.PatientDashboardComponent) },
      { path: 'appointments',    loadComponent: () => import('./features/patient/appointments/appointments.component').then(m => m.PatientAppointmentsComponent) },
      { path: 'book',            loadComponent: () => import('./features/patient/book/book.component').then(m => m.PatientBookComponent) },
      { path: 'medical-history', loadComponent: () => import('./features/patient/medical-history/medical-history.component').then(m => m.PatientHistoryComponent) },
      { path: 'profile',         loadComponent: () => import('./features/patient/profile/profile.component').then(m => m.PatientProfileComponent) },
      { path: 'notifications',   loadComponent: () => import('./features/patient/notifications/notifications.component').then(m => m.PatientNotificationsComponent) },
      { path: 'appointments/:id/confirmation', loadComponent: () => import('./features/patient/appointment-confirmation/appointment-confirmation.component').then(m => m.AppointmentConfirmationComponent) }
    ]
  },

  {
    path: 'doctor',
    canActivate: [authGuard, roleGuard(['DOCTOR'])],
    loadComponent: () => import('./shared/layout/shell.component').then(m => m.ShellComponent),
    data: { theme: 'doctor' },
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard',     loadComponent: () => import('./features/doctor/dashboard/dashboard.component').then(m => m.DoctorDashboardComponent) },
      { path: 'appointments',  loadComponent: () => import('./features/doctor/appointments/appointments.component').then(m => m.DoctorAppointmentsComponent) },
      { path: 'schedule',      loadComponent: () => import('./features/doctor/schedule/schedule.component').then(m => m.DoctorScheduleComponent) },
      { path: 'patients',      loadComponent: () => import('./features/doctor/patients/patients.component').then(m => m.DoctorPatientsComponent) },
      { path: 'records',       loadComponent: () => import('./features/doctor/records/records.component').then(m => m.DoctorRecordsComponent) },
      { path: 'profile',       loadComponent: () => import('./features/doctor/profile/profile.component').then(m => m.DoctorProfilePageComponent) },
      { path: 'notifications', loadComponent: () => import('./features/doctor/notifications/notifications.component').then(m => m.DoctorNotificationsComponent) }
    ]
  },

  {
    path: 'admin',
    canActivate: [authGuard, roleGuard(['ADMIN'])],
    loadComponent: () => import('./shared/layout/shell.component').then(m => m.ShellComponent),
    data: { theme: 'admin' },
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard',     loadComponent: () => import('./features/admin/dashboard/dashboard.component').then(m => m.AdminDashboardComponent) },
      { path: 'patients',      loadComponent: () => import('./features/admin/patients/patients.component').then(m => m.AdminPatientsComponent) },
      { path: 'doctors',       loadComponent: () => import('./features/admin/doctors/doctors.component').then(m => m.AdminDoctorsComponent) },
      { path: 'appointments',  loadComponent: () => import('./features/admin/appointments/appointments.component').then(m => m.AdminAppointmentsComponent) },
      { path: 'notifications', loadComponent: () => import('./features/admin/notifications/notifications.component').then(m => m.AdminNotificationsComponent) },
      { path: 'diagnostics',   loadComponent: () => import('./features/admin/diagnostics/diagnostics.component').then(m => m.AdminDiagnosticsComponent) }
    ]
  },

  { path: '**', redirectTo: '' }
];
