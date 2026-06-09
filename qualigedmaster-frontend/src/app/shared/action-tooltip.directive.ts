import { Directive, ElementRef, HostListener, Input, OnDestroy, Renderer2 } from '@angular/core';

@Directive({
  selector: '[appActionTooltip]',
  standalone: true,
})
export class ActionTooltipDirective implements OnDestroy {
  @Input('appActionTooltip') text = '';

  private tipEl: HTMLElement | null = null;
  private readonly onScroll = (): void => this.position();

  constructor(
    private readonly host: ElementRef<HTMLElement>,
    private readonly renderer: Renderer2,
  ) {}

  @HostListener('mouseenter')
  @HostListener('focusin')
  show(): void {
    const label = this.text?.trim();
    if (!label || this.tipEl) return;

    this.tipEl = this.renderer.createElement('span');
    this.renderer.addClass(this.tipEl, 'doc-action-tip-float');
    this.renderer.setAttribute(this.tipEl, 'role', 'tooltip');
    this.renderer.appendChild(this.tipEl, this.renderer.createText(label));
    this.renderer.appendChild(document.body, this.tipEl);
    this.position();
    window.addEventListener('scroll', this.onScroll, true);
    window.addEventListener('resize', this.onScroll);
  }

  @HostListener('mouseleave')
  @HostListener('focusout')
  hide(): void {
    this.destroyTip();
  }

  ngOnDestroy(): void {
    this.destroyTip();
  }

  private position(): void {
    if (!this.tipEl) return;
    const rect = this.host.nativeElement.getBoundingClientRect();
    this.tipEl.style.left = `${rect.left + rect.width / 2}px`;
    this.tipEl.style.top = `${rect.top - 8}px`;
  }

  private destroyTip(): void {
    window.removeEventListener('scroll', this.onScroll, true);
    window.removeEventListener('resize', this.onScroll);
    if (this.tipEl) {
      this.renderer.removeChild(document.body, this.tipEl);
      this.tipEl = null;
    }
  }
}
