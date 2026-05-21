import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, NgClass } from '@angular/common';
import { FormsModule } from '@angular/forms';

import { Router, RouterLink } from '@angular/router';

import { TopbarComponent } from '../../../shared/layout/topbar.component';
import { IconComponent } from '../../../shared/ui/icon.component';

import { AuthService } from '../../../core/auth/auth.service';
import { ProfileApi } from '../../../core/api/profile.service';
import { SlotApi } from '../../../core/api/slot.service';
import { Slot } from '../../../core/models/models';

@Component({
  selector: 'app-doctor-schedule',
  standalone: true,
  imports: [DatePipe, NgClass, FormsModule, RouterLink, TopbarComponent, IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './schedule.component.html',
  styleUrl:    './schedule.component.css',
})
export class DoctorScheduleComponent implements OnInit {
  private auth = inject(AuthService);
  private prof = inject(ProfileApi);
  private api  = inject(SlotApi);

  todayIso = new Date().toISOString().slice(0, 10);
  date     = this.todayIso;
  times    = '';

  saving             = signal(false);
  loading            = signal(true);
  msg                = signal<string | null>(null);
  error              = signal<string | null>(null);
  needsProfileSetup  = signal(false);

  slots    = signal<Slot[]>([]);
  doctorId = signal<number | null>(null);

  /** Stable layout placeholders while loading. */
  skeletons = Array.from({ length: 10 });

  sorted = computed(() => [...this.slots()].sort((a, b) => a.startTime.localeCompare(b.startTime)));

  /**
   * What the user typed, normalised to HH:mm 24h.
   *
   * NOTE: this is a plain method, NOT a computed(), because `times` is
   * a plain string field bound via ngModel â€” not a signal. A computed
   * with no signal deps would memoise once and never re-evaluate.
   */
  parsed(): string[] { return this.parseTimes(this.times); }

  countByStatus(s: 'AVAILABLE' | 'HELD' | 'BOOKED' | 'BLOCKED'): number {
    return this.slots().filter(x => x.status === s).length;
  }

  ngOnInit(): void {
    const uid = this.auth.userId();
    if (!uid) return;
    this.prof.doctorByUserId(uid).subscribe({
      next: p => { this.doctorId.set(p.doctorId); this.reload(); },
      error: () => {
        this.loading.set(false);
        this.needsProfileSetup.set(true);
        this.error.set(null);   // banner above replaces the inline error
      }
    });
  }

  reload(): void {
    const id = this.doctorId();
    if (!id) return;
    this.loading.set(true);
    this.api.byDoctorAndDate(id, this.date).subscribe({
      next: s => { this.slots.set(s); this.loading.set(false); },
      error: e => {
        this.loading.set(false);
        console.error('[schedule] reload failed', e);
        this.error.set(e?.error?.error || 'Could not load slots.');
      }
    });
  }

  preset(kind: 'morning' | 'afternoon' | 'evening'): void {
    if (kind === 'morning')   this.times = '09:00, 09:30, 10:00, 10:30, 11:00, 11:30';
    if (kind === 'afternoon') this.times = '14:00, 14:30, 15:00, 15:30, 16:00, 16:30';
    if (kind === 'evening')   this.times = '18:00, 18:30, 19:00, 19:30';
  }

  bulkAdd(): void {
    const id = this.doctorId();
    if (!id) { this.error.set('No doctor profile loaded.'); return; }

    this.error.set(null); this.msg.set(null);

    // 1. Validate the date â€” required, must be ISO yyyy-MM-dd, not in the past.
    if (!this.date || !/^\d{4}-\d{2}-\d{2}$/.test(this.date)) {
      this.error.set('Please pick a valid date.');
      return;
    }
    if (this.date < this.todayIso) {
      this.error.set('Cannot create slots for a past date.');
      return;
    }

    // 2. Validate the times list.
    const list = this.parsed();
    if (!list.length) {
      this.error.set('Enter at least one valid time like 09:00, 09:30.');
      return;
    }

    // 3. If the date is today, refuse times that have already passed â€”
    //    saves a round-trip and prevents zombie data.
    if (this.date === this.todayIso) {
      const now = new Date();
      const future = list.filter(t => {
        const slotMoment = new Date(`${this.date}T${t}:00`);
        return slotMoment > now;
      });
      if (!future.length) {
        this.error.set('All entered times are already in the past for today. Pick later times or a future date.');
        return;
      }
      if (future.length < list.length) {
        console.info(`[schedule] dropping ${list.length - future.length} past time(s) for today`);
      }
      this.saveSlots(id, future);
      return;
    }

    this.saveSlots(id, list);
  }

  private saveSlots(id: number, list: string[]): void {
    this.saving.set(true);
    this.api.createBulk(id, this.date, list).subscribe({
      next: created => {
        this.saving.set(false);
        this.msg.set(`${created.length} slot${created.length === 1 ? '' : 's'} added.`);
        this.times = '';
        this.reload();
      },
      error: e => {
        this.saving.set(false);
        console.error('[schedule] bulkAdd failed', e);
        let msg = 'Failed to add slots.';
        if (e?.status === 0)         msg = 'Cannot reach the server. Is the gateway up on :8083?';
        else if (e?.status === 403)  msg = 'You are not allowed to create these slots.';
        else if (e?.status === 409)  msg = e?.error?.error || 'Some of these slots already exist.';
        else if (e?.error?.error)    msg = e.error.error;
        else if (e?.error?.message)  msg = e.error.message;
        else if (typeof e?.error === 'string') msg = e.error;
        this.error.set(msg);
      }
    });
  }

  block(s: Slot): void {
    if (!confirm(`Block the ${s.startTime} slot? Patients won't be able to book it.`)) return;
    this.api.block(s.slotId).subscribe({
      next: u => this.slots.update(arr => arr.map(x => x.slotId === u.slotId ? u : x)),
      error: e => this.error.set(e?.error?.error || 'Could not block this slot.')
    });
  }

  /** Converts "HH:mm" or "HH:mm:ss" â†’ "h:mm AM/PM". e.g. "18:00:00" â†’ "6:00 PM" */
  to12h(time: string): string {
    if (!time) return time;
    const [hStr, mStr] = time.split(':');
    const h  = Number(hStr);
    const m  = Number(mStr ?? 0);
    const period = h >= 12 ? 'PM' : 'AM';
    const hour   = h % 12 || 12;
    return `${hour}:${String(m).padStart(2, '0')} ${period}`;
  }

  badge(status: string): string {
    switch (status) {
      case 'AVAILABLE': return 'bg-emerald-50 border-emerald-100 text-emerald-700';
      case 'HELD':      return 'bg-amber-50  border-amber-100  text-amber-700';
      case 'BOOKED':    return 'bg-rose-50   border-rose-100   text-rose-700';
      default:          return 'bg-ink-100   border-ink-100    text-ink-500';
    }
  }

  /**
   * Accept many input forms and normalise to "HH:mm".
   *   "9", "9 am", "9:30", "9.30 PM", "21:00" â†’ "09:00", "09:00", "09:30", "21:30", "21:00"
   * Returns deduplicated, sorted, valid 00:00â€“23:59 strings only.
   */
  private parseTimes(raw: string): string[] {
    if (!raw) return [];
    const out = new Set<string>();
    for (let token of raw.split(/[,;\n]+/)) {
      token = token.trim().toLowerCase();
      if (!token) continue;
      const ampm = /(am|pm)/.exec(token)?.[1];
      token = token.replace(/(am|pm)/, '').trim();
      const m = /^(\d{1,2})[:.\s]?(\d{0,2})$/.exec(token);
      if (!m) continue;
      let h = parseInt(m[1] || '', 10);
      let mn = parseInt((m[2] || '0').padEnd(2, '0').slice(0, 2), 10);
      if (Number.isNaN(h) || Number.isNaN(mn)) continue;
      if (ampm === 'pm' && h < 12) h += 12;
      if (ampm === 'am' && h === 12) h = 0;
      if (h < 0 || h > 23 || mn < 0 || mn > 59) continue;
      out.add(`${String(h).padStart(2, '0')}:${String(mn).padStart(2, '0')}`);
    }
    return [...out].sort();
  }
}
