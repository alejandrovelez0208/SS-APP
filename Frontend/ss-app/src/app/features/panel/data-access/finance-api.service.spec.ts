import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from 'environments/environment';
import { FinanceApiService } from './finance-api.service';

describe('FinanceApiService', () => {
  let service: FinanceApiService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(FinanceApiService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    http.verify();
  });

  it('envia el pedido de plan como multipart con planCode, periodMonths, file y note', () => {
    const file = new File(['%PDF-1.4'], 'comprobante.pdf', { type: 'application/pdf' });
    let orderId: number | undefined;

    service.createPlanOrder('PRO', 2, file, '  Pago plan Pro  ').subscribe((order) => {
      orderId = order.id;
    });

    const request = http.expectOne(`${environment.apiUrl}credits/orders/plan`);
    expect(request.request.method).toBe('POST');
    const body = request.request.body as FormData;
    expect(body instanceof FormData).toBe(true);
    expect(body.get('planCode')).toBe('PRO');
    expect(body.get('periodMonths')).toBe('2');
    expect(body.get('note')).toBe('Pago plan Pro');
    expect(body.get('file')).toBeTruthy();

    request.flush({
      id: 44,
      credits: 0,
      amountCop: 138000,
      status: 'PENDING',
      note: 'Pago plan Pro',
      orderType: 'PLAN',
      planCode: 'PRO',
      periodMonths: 2,
      rejectionReason: null,
      createdAt: '2026-12-28T12:00:00Z',
      hasProof: true,
    });

    expect(orderId).toBe(44);
  });

  it('omite la nota cuando esta vacia', () => {
    const file = new File(['png'], 'comprobante.png', { type: 'image/png' });

    service.createPlanOrder('AGENCY_3', 1, file, '   ').subscribe();

    const request = http.expectOne(`${environment.apiUrl}credits/orders/plan`);
    const body = request.request.body as FormData;
    expect(body.get('planCode')).toBe('AGENCY_3');
    expect(body.get('periodMonths')).toBe('1');
    expect(body.has('note')).toBe(false);
    request.flush({});
  });
});
