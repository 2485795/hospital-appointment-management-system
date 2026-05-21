import { ChangeDetectionStrategy, Component, Input, computed, inject } from '@angular/core';
import { NgClass } from '@angular/common';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { IconComponent } from '../ui/icon.component';
import { AuthService } from '../../core/auth/auth.service';

export interface NavItem {
  label: string;
  icon: any;
  link: string;
  badge?: number | null;
}

export interface NavGroup {
  title: string;
  items: NavItem[];
}

@Component({
  selector: 'app-sidebar',
  standalone: true,
  imports: [NgClass, RouterLink, RouterLinkActive, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  styleUrl: './sidebar.component.css',
  template: `
    <aside class="h-screen w-64 shrink-0 flex flex-col text-white"
           [ngClass]="bgClass">
      <!-- Brand -->
      <div class="p-5 flex items-center gap-3">
        <div class="w-11 h-11 rounded-2xl bg-white/10 grid place-content-center">
          <span class="text-2xl font-bold">+</span>
        </div>
        <div class="min-w-0">
          <div class="text-lg font-bold leading-tight">HAMS</div>
          <div class="text-xs opacity-70 capitalize">{{ portal }} Portal</div>
        </div>
      </div>

      <nav class="flex-1 overflow-y-auto px-3 pb-4 space-y-6">
        @for (group of groups; track group.title) {
          <div>
            <div class="px-3 pb-2 text-[11px] font-semibold uppercase tracking-wider opacity-60">
              {{ group.title }}
            </div>
            @for (item of group.items; track item.link) {
              <a [routerLink]="item.link"
                 routerLinkActive="bg-white/15 ring-1 ring-white/10"
                 class="flex items-center gap-3 px-3 py-2.5 rounded-xl hover:bg-white/10 transition">
                <app-icon [name]="item.icon" [size]="18" cls="opacity-90" />
                <span class="flex-1 text-sm">{{ item.label }}</span>
                @if (item.badge) {
                  <span class="text-[11px] font-bold bg-rose-500 text-white px-2 py-0.5 rounded-full">{{ item.badge }}</span>
                }
              </a>
            }
          </div>
        }
      </nav>

      <!-- User -->
      <div class="p-3 border-t border-white/10">
        <div class="flex items-center gap-3 p-2">
          <div class="w-10 h-10 rounded-full bg-white/15 grid place-content-center font-semibold">
            {{ initials() }}
          </div>
          <div class="min-w-0 flex-1">
            <div class="text-sm font-semibold truncate">{{ displayName }}</div>
            <div class="text-[11px] opacity-70 truncate">{{ subtitle }}</div>
          </div>
        </div>
        <button (click)="signOut()"
                class="mt-2 w-full flex items-center gap-3 px-3 py-2 rounded-xl hover:bg-white/10">
          <app-icon name="logout" [size]="18" />
          <span class="text-sm">Sign out</span>
        </button>
      </div>
    </aside>
  `
})
export class SidebarComponent {
  @Input({ required: true }) portal!: 'patient' | 'doctor' | 'admin';
  @Input({ required: true }) groups: NavGroup[] = [];
  @Input() displayName = '';
  @Input() subtitle    = '';

  private auth = inject(AuthService);

  initials = computed(() => {
    const n = this.displayName?.trim() || this.auth.email() || '';
    const parts = n.split(/[\s@.]+/).filter(Boolean);
    return ((parts[0]?.[0] ?? '') + (parts[1]?.[0] ?? '')).toUpperCase() || 'U';
  });

  get bgClass(): string {
    switch (this.portal) {
      case 'doctor': return 'bg-doctor-900';
      case 'admin':  return 'bg-admin-900';
      default:       return 'bg-brand-900';
    }
  }

  signOut(): void { this.auth.logout(); }
}
