import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { IconComponent } from '../../shared/ui/icon.component';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [RouterLink, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './home.component.html',
  styleUrl:    './home.component.css'
})
export class HomeComponent {

  stats = [
    { value: '1,200+', label: 'Patients Served' },
    { value: '86',     label: 'Specialist Doctors' },
    { value: '99.9%',  label: 'System Uptime' }
  ];

  features = [
    { icon: 'calendar', bg: 'bg-brand-50',  color: 'text-brand-600',  accent: 'bg-gradient-to-r from-brand-500 to-brand-600',
      title: 'Appointment Booking',
      desc:  'Book, reschedule, or cancel appointments with your doctors in seconds from any device.' },
    { icon: 'notes',    bg: 'bg-blue-50',   color: 'text-blue-600',   accent: 'bg-gradient-to-r from-blue-500 to-blue-600',
      title: 'Medical Records',
      desc:  'Access your complete medical history, prescriptions, and test results securely anytime.' },
    { icon: 'bell',     bg: 'bg-amber-50',  color: 'text-amber-500',  accent: 'bg-gradient-to-r from-amber-400 to-orange-400',
      title: 'Smart Notifications',
      desc:  'Receive automated reminders for upcoming appointments and health checkups.' },
    { icon: 'doctor',   bg: 'bg-doctor-50', color: 'text-doctor-500', accent: 'bg-gradient-to-r from-doctor-500 to-doctor-600',
      title: 'Doctor Management',
      desc:  'Manage doctor schedules, availability slots, and patient assignments with ease.' },
    { icon: 'shield',   bg: 'bg-green-50',  color: 'text-green-600',  accent: 'bg-gradient-to-r from-green-500 to-emerald-500',
      title: 'Secure & Private',
      desc:  'Your health data is encrypted end-to-end, visible only to you and your care team.' },
    { icon: 'chart',    bg: 'bg-admin-50',  color: 'text-admin-500',  accent: 'bg-gradient-to-r from-admin-500 to-admin-600',
      title: 'Admin Dashboard',
      desc:  'Full administrative oversight of patients, doctors, appointments, and system health.' }
  ];

  steps = [
    { title: 'Create an Account',
      desc:  'Sign up as a patient or join as a healthcare provider in under two minutes.' },
    { title: 'Book an Appointment',
      desc:  'Search available doctors by speciality and choose your preferred time slot.' },
    { title: 'Manage Your Care',
      desc:  'Track appointments, get reminders, and review your full medical history anytime.' }
  ];
}
