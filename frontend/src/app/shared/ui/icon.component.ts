import { ChangeDetectionStrategy, Component, Input } from '@angular/core';

/**
 * Inline SVG icon set. Renders each icon as a literal SVG block in the
 * template (Angular compiles this into the SVG namespace correctly). Using
 * [innerHTML] on an <svg> would leave the inserted <path> elements unrendered
 * because the browser treats them as HTML, not SVG.
 */
@Component({
  selector: 'app-icon',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <svg xmlns="http://www.w3.org/2000/svg"
         viewBox="0 0 24 24" fill="none"
         stroke="currentColor" stroke-width="1.8"
         stroke-linecap="round" stroke-linejoin="round"
         [attr.width]="size" [attr.height]="size"
         [class]="cls">
      @switch (name) {
        @case ('dashboard') {
          <rect x="3"  y="3"  width="7" height="7" rx="1.5"/>
          <rect x="14" y="3"  width="7" height="7" rx="1.5"/>
          <rect x="3"  y="14" width="7" height="7" rx="1.5"/>
          <rect x="14" y="14" width="7" height="7" rx="1.5"/>
        }
        @case ('calendar') {
          <rect x="3" y="4" width="18" height="17" rx="2"/>
          <path d="M3 9h18M8 2v4M16 2v4"/>
        }
        @case ('user') {
          <circle cx="12" cy="8" r="4"/>
          <path d="M4 21c0-4 4-7 8-7s8 3 8 7"/>
        }
        @case ('users') {
          <circle cx="9" cy="8" r="3.5"/>
          <path d="M2 21c0-3.5 3-6 7-6s7 2.5 7 6"/>
          <circle cx="17.5" cy="9.5" r="2.5"/>
          <path d="M22 19c0-2.5-2-4.5-4.5-4.5"/>
        }
        @case ('doctor') {
          <circle cx="12" cy="8" r="4"/>
          <path d="M5 22v-2a4 4 0 0 1 4-4h6a4 4 0 0 1 4 4v2"/>
          <path d="M12 13v3M10.5 14.5h3" stroke-width="1.5"/>
        }
        @case ('hospital') {
          <path d="M3 21h18"/><path d="M5 21V8l7-5 7 5v13"/>
          <path d="M10 12h4M12 10v4M9 21v-4h6v4"/>
        }
        @case ('notes') {
          <path d="M14 3H6a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V9z"/>
          <path d="M14 3v6h6"/><path d="M8 13h8M8 17h6"/>
        }
        @case ('bell') {
          <path d="M6 8a6 6 0 0 1 12 0c0 7 3 8 3 8H3s3-1 3-8"/>
          <path d="M10 21a2 2 0 0 0 4 0"/>
        }
        @case ('settings') {
          <circle cx="12" cy="12" r="3"/>
          <path d="M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1A1.7 1.7 0 0 0 4.6 15 1.7 1.7 0 0 0 3 14H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z"/>
        }
        @case ('chart') {
          <path d="M3 3v18h18"/><path d="M7 14l4-4 3 3 5-6"/>
        }
        @case ('logout') {
          <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/>
          <path d="M16 17l5-5-5-5M21 12H9"/>
        }
        @case ('plus')       { <path d="M12 5v14M5 12h14"/> }
        @case ('check')      { <path d="M5 12l5 5L20 7"/> }
        @case ('x')          { <path d="M6 6l12 12M18 6L6 18"/> }
        @case ('arrow-left') { <path d="M19 12H5M12 19l-7-7 7-7"/> }
        @case ('edit')  { <path d="M12 20h9"/><path d="M16.5 3.5a2.1 2.1 0 0 1 3 3L7 19l-4 1 1-4z"/> }
        @case ('trash') { <path d="M3 6h18M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/> }
        @case ('search') { <circle cx="11" cy="11" r="7"/><path d="M21 21l-4.3-4.3"/> }
        @case ('eye') { <path d="M2 12s4-7 10-7 10 7 10 7-4 7-10 7S2 12 2 12z"/><circle cx="12" cy="12" r="3"/> }
        @case ('eyeOff') {
          <path d="M17.94 17.94A10 10 0 0 1 12 19c-6 0-10-7-10-7a18 18 0 0 1 4-5"/>
          <path d="M9.9 4.24A10 10 0 0 1 12 4c6 0 10 7 10 7a17 17 0 0 1-3.06 4.07"/>
          <path d="M1 1l22 22"/>
        }
        @case ('mail') { <rect x="3" y="5" width="18" height="14" rx="2"/><path d="M3 7l9 6 9-6"/> }
        @case ('lock') { <rect x="4" y="11" width="16" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/> }
        @case ('clock') { <circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/> }
        @case ('shield') { <path d="M12 2l8 4v6c0 5-3.5 9-8 10-4.5-1-8-5-8-10V6z"/> }
        @case ('alert')  {
          <path d="M10.3 3.9 1.8 18a2 2 0 0 0 1.7 3h17a2 2 0 0 0 1.7-3L13.7 3.9a2 2 0 0 0-3.4 0z"/>
          <path d="M12 9v4M12 17h.01"/>
        }
        @case ('download') { <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><path d="M7 10l5 5 5-5M12 15V3"/> }
        @case ('upload')   { <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><path d="M17 8l-5-5-5 5M12 3v12"/> }
        @case ('google') {
          <path fill="currentColor" stroke="none" d="M21.6 12.2c0-.6-.1-1.2-.2-1.7H12v3.4h5.4a4.6 4.6 0 0 1-2 3v2.5h3.2c1.9-1.7 3-4.3 3-7.2z"/>
          <path fill="currentColor" stroke="none" d="M12 22c2.7 0 5-.9 6.6-2.5l-3.2-2.5c-.9.6-2 1-3.4 1-2.6 0-4.8-1.7-5.6-4H3.1v2.5C4.7 19.6 8 22 12 22z"/>
          <path fill="currentColor" stroke="none" d="M6.4 14a6 6 0 0 1 0-4V7.5H3.1a10 10 0 0 0 0 9z"/>
          <path fill="currentColor" stroke="none" d="M12 6c1.4 0 2.7.5 3.7 1.4l2.8-2.8C16.9 3 14.7 2 12 2 8 2 4.7 4.4 3.1 7.5L6.4 10c.8-2.3 3-4 5.6-4z"/>
        }
        @case ('github') {
          <path fill="currentColor" stroke="none" d="M12 .5a11.5 11.5 0 0 0-3.6 22.4c.6.1.8-.3.8-.6v-2.1c-3.3.7-4-1.6-4-1.6-.5-1.3-1.3-1.6-1.3-1.6-1.1-.7.1-.7.1-.7 1.2.1 1.8 1.2 1.8 1.2 1 1.8 2.8 1.3 3.5 1 .1-.8.4-1.3.8-1.6-2.6-.3-5.4-1.3-5.4-5.9 0-1.3.5-2.4 1.2-3.2-.1-.3-.5-1.5.1-3.1 0 0 1-.3 3.3 1.2a11.4 11.4 0 0 1 6 0c2.3-1.5 3.3-1.2 3.3-1.2.6 1.6.2 2.8.1 3.1.7.8 1.2 1.9 1.2 3.2 0 4.6-2.8 5.6-5.4 5.9.4.4.8 1.1.8 2.2v3.3c0 .3.2.7.8.6A11.5 11.5 0 0 0 12 .5z"/>
        }
        @case ('heart') {
          <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78L12 21l8.84-8.61a5.5 5.5 0 0 0 0-7.78z"/>
        }
        @case ('stethoscope') {
          <path d="M4 3v4a4 4 0 0 0 8 0V3"/>
          <path d="M6 19a4 4 0 0 0 8 0v-2"/>
          <circle cx="20" cy="10" r="2"/>
          <path d="M14 11v3a4 4 0 0 0 4 4 2 2 0 0 0 2-2v-4"/>
        }
        @default { <circle cx="12" cy="12" r="2"/> }
      }
    </svg>
  `
})
export class IconComponent {
  @Input({ required: true }) name!: string;
  @Input() size = 20;
  @Input() cls  = '';
}
