import { describe, expect, it } from 'vitest';
import { PublicPlan } from './finance-api.service';
import {
  PROOF_MAX_BYTES,
  planAudience,
  planTotal,
  validatePlanOrder,
  validateProofFile,
} from './plan-order-rules';

const proPlan: PublicPlan = {
  code: 'PRO',
  name: 'Pro',
  priceCop: 69000,
  maxProfiles: 3,
  includedBoosts: 2,
  maxPhotos: 12,
  analytics: true,
  features: 'Sello de identidad',
  benefits: ['Sello de identidad'],
  audience: 'INDEPENDENT',
  active: true,
};

const agencyPlan: PublicPlan = {
  ...proPlan,
  code: 'AGENCY_3',
  name: 'Agency 3',
  priceCop: 149000,
  audience: 'AGENCY',
};

const proof = { name: 'pago.png', type: 'image/png', size: 1024 };

describe('plan-order-rules', () => {
  it('calcula el total con el precio del plan y el periodo', () => {
    expect(planTotal(proPlan, 1)).toBe(69000);
    expect(planTotal(proPlan, 3)).toBe(207000);
    expect(planTotal(proPlan, 13)).toBe(0);
    expect(planTotal(proPlan, 0)).toBe(0);
  });

  it('resuelve la audiencia por el campo o por el codigo del plan', () => {
    expect(planAudience(proPlan)).toBe('INDEPENDENT');
    expect(planAudience(agencyPlan)).toBe('AGENCY');
    expect(planAudience({ ...proPlan, audience: null, code: 'AGENCY_8' })).toBe('AGENCY');
  });

  it('valida el comprobante: requerido, tipo y tamano', () => {
    expect(validateProofFile(null)).toBe('Adjunta el comprobante de pago.');
    expect(validateProofFile({ ...proof, type: 'text/plain' })).toContain('JPG, PNG, WEBP o un PDF');
    expect(validateProofFile({ ...proof, size: PROOF_MAX_BYTES + 1 })).toContain('5 MB');
    expect(validateProofFile({ ...proof, size: PROOF_MAX_BYTES })).toBeNull();
    expect(validateProofFile({ ...proof, type: 'application/pdf' })).toBeNull();
    expect(validateProofFile({ ...proof, type: 'image/jpeg' })).toBeNull();
    expect(validateProofFile({ ...proof, type: 'image/webp' })).toBeNull();
  });

  it('rechaza plan sin seleccionar o periodo fuera de rango', () => {
    expect(
      validatePlanOrder({
        plan: null,
        accountType: 'INDEPENDENT',
        periodMonths: 1,
        proof,
        hasPendingPlanOrder: false,
      }),
    ).toBe('Selecciona un plan.');
    expect(
      validatePlanOrder({
        plan: proPlan,
        accountType: 'INDEPENDENT',
        periodMonths: 13,
        proof,
        hasPendingPlanOrder: false,
      }),
    ).toContain('entre 1 y 12 meses');
  });

  it('bloquea audiencia que no corresponde a la cuenta', () => {
    expect(
      validatePlanOrder({
        plan: agencyPlan,
        accountType: 'INDEPENDENT',
        periodMonths: 1,
        proof,
        hasPendingPlanOrder: false,
      }),
    ).toBe('El plan Agency 3 no corresponde a tu tipo de cuenta (independiente).');
    expect(
      validatePlanOrder({
        plan: proPlan,
        accountType: 'AGENCY',
        periodMonths: 1,
        proof,
        hasPendingPlanOrder: false,
      }),
    ).toBe('El plan Pro no corresponde a tu tipo de cuenta (agencia).');
    expect(
      validatePlanOrder({
        plan: proPlan,
        accountType: 'MEMBER',
        periodMonths: 1,
        proof,
        hasPendingPlanOrder: false,
      }),
    ).toBe('Solo las cuentas de anunciantes pueden contratar un plan.');
  });

  it('bloquea pedidos de plan pendientes y comprobantes faltantes', () => {
    expect(
      validatePlanOrder({
        plan: proPlan,
        accountType: 'INDEPENDENT',
        periodMonths: 1,
        proof,
        hasPendingPlanOrder: true,
      }),
    ).toBe('Ya tienes un pedido de plan pendiente de revisión.');
    expect(
      validatePlanOrder({
        plan: proPlan,
        accountType: 'INDEPENDENT',
        periodMonths: 1,
        proof: null,
        hasPendingPlanOrder: false,
      }),
    ).toBe('Adjunta el comprobante de pago.');
  });

  it('permite enviar un pedido valido', () => {
    expect(
      validatePlanOrder({
        plan: proPlan,
        accountType: 'INDEPENDENT',
        periodMonths: 1,
        proof,
        hasPendingPlanOrder: false,
      }),
    ).toBeNull();
    expect(
      validatePlanOrder({
        plan: agencyPlan,
        accountType: 'AGENCY',
        periodMonths: 6,
        proof: { name: 'pago.pdf', type: 'application/pdf', size: 2048 },
        hasPendingPlanOrder: false,
      }),
    ).toBeNull();
  });

  it('no permite contratar planes gratuitos', () => {
    const freePlan = { ...proPlan, code: 'FREE', priceCop: 0 };
    expect(
      validatePlanOrder({
        plan: freePlan,
        accountType: 'INDEPENDENT',
        periodMonths: 1,
        proof,
        hasPendingPlanOrder: false,
      }),
    ).toBe('El plan seleccionado no requiere pago.');
  });
});
