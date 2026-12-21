import { ComponentFixture, TestBed } from '@angular/core/testing';

import { BrandLogo } from './brand-logo';

describe('BrandLogo', () => {
  let component: BrandLogo;
  let fixture: ComponentFixture<BrandLogo>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [BrandLogo],
    }).compileComponents();

    fixture = TestBed.createComponent(BrandLogo);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('aplica la clase compacta cuando se usa en el panel', () => {
    fixture.componentRef.setInput('variant', 'compact');
    fixture.detectChanges();

    expect(fixture.nativeElement.classList.contains('brand-logo--compact')).toBe(true);
  });
});
