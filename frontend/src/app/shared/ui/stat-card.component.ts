import { ChangeDetectionStrategy, Component, Input } from '@angular/core';
import { IconComponent } from './icon.component';

@Component({
  selector: 'app-stat-card',
  standalone: true,
  imports: [IconComponent],
  changeDetection: ChangeDetectionStrategy.OnPush,

  /* ─── Scoped styles ──────────────────────────────────────────────────
     :host fills its wrapper so all cards in a grid row reach equal height.
     --sc-bg is set from [style.--sc-bg]="iconBg" on sc-wrap — this lets
     each card's hover colour match its own icon background dynamically.
  ─────────────────────────────────────────────────────────────────────── */
  styles: [`
    :host {
      display: block;
      height: 100%;
    }

    /* ── Card shell ── */
    .sc-wrap {
      height: 100%;
      overflow: hidden;
      position: relative;
      cursor: default;
      transition: background-color 0.26s ease;
    }

    /* Subtle shimmer overlay that fades in on hover */
    .sc-wrap::after {
      content: '';
      position: absolute;
      inset: 0;
      background: linear-gradient(
        135deg,
        rgba(255,255,255,0.70) 0%,
        rgba(255,255,255,0)    60%
      );
      opacity: 0;
      transition: opacity 0.26s ease;
      pointer-events: none;
    }
    .sc-wrap:hover::after { opacity: 1; }

    /* Tint the card with its own icon colour on hover */
    .sc-wrap:hover {
      background-color: var(--sc-bg, #f0f7ff);
    }

    /* ── Icon box ── */
    .sc-icon {
      flex-shrink: 0;
      position: relative;
      z-index: 1;
      transition:
        transform 0.32s cubic-bezier(0.34, 1.56, 0.64, 1),
        filter    0.28s ease;
    }
    .sc-wrap:hover .sc-icon {
      transform: scale(1.18) rotate(-6deg);
      filter: drop-shadow(0 4px 12px rgba(0,0,0,0.18));
    }

    /* ── Stat value ── */
    .sc-value {
      display: inline-block;
      transition: transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1);
    }
    .sc-wrap:hover .sc-value { transform: scale(1.06); }

    /* ── Label ── */
    .sc-label { transition: color 0.20s ease; }
    .sc-wrap:hover .sc-label { color: #1f2937; }
  `],

  template: `
    <div class="sc-wrap card p-5 flex items-center gap-5"
         [style.--sc-bg]="iconBg">

      <!-- Icon bubble -->
      <div class="sc-icon rounded-2xl flex items-center justify-center"
           [style.background]="iconBg"
           [style.color]="iconFg"
           [style.width.px]="56"
           [style.height.px]="56">
        <app-icon [name]="icon" [size]="26" />
      </div>

      <!-- Text -->
      <div class="min-w-0">
        <div class="sc-label text-sm text-ink-500">{{ label }}</div>
        <div class="sc-value text-3xl font-bold leading-tight tracking-tight">{{ value }}</div>
        @if (sub) {
          <div class="text-xs text-ink-500 mt-1">{{ sub }}</div>
        }
      </div>

    </div>
  `
})
export class StatCardComponent {
  @Input({ required: true }) label!: string;
  @Input({ required: true }) value!: string | number;
  @Input() sub?: string;
  @Input() icon: any = 'dashboard';
  @Input() iconBg = '#e0f2fe';
  @Input() iconFg = '#0369a1';
}
