import { PublicPlan } from './finance-api.service';

export type AccountAudience = 'INDEPENDENT' | 'AGENCY';

export interface PlanProofFile {
  name: string;
  type: string;
  size: number;
}

export const PLAN_PERIOD_MIN = 1;
export const PLAN_PERIOD_MAX = 12;
export const PLAN_PERIOD_OPTIONS = Array.from(
  { length: PLAN_PERIOD_MAX - PLAN_PERIOD_MIN + 1 },
  (_, index) => PLAN_PERIOD_MIN + index,
);
export const PROOF_ACCEPT = 'image/jpeg,image/png,image/webp,application/pdf';
export const PROOF_ALLOWED_TYPES = [
  'image/jpeg',
  'image/png',
  'image/webp',
  'application/pdf',
];
export const PROOF_MAX_BYTES = 5 * 1024 * 1024;

export function planAudience(plan: PublicPlan): AccountAudience {
  if (plan.audience === 'AGENCY' || plan.audience === 'INDEPENDENT') {
    return plan.audience;
  }
  return plan.code?.toLowerCase().startsWith('agency') ? 'AGENCY' : 'INDEPENDENT';
}

export function planTotal(plan: PublicPlan, periodMonths: number): number {
  const months = Math.trunc(Number(periodMonths) || 0);
  if (months < PLAN_PERIOD_MIN || months > PLAN_PERIOD_MAX) {
    return 0;
  }
  return plan.priceCop * months;
}

export function validateProofFile(file: PlanProofFile | null | undefined): string | null {
  if (!file) {
    return 'Adjunta el comprobante de pago.';
  }
  const type = (file.type || '').toLowerCase();
  if (!PROOF_ALLOWED_TYPES.includes(type)) {
    return 'El comprobante debe ser una imagen JPG, PNG, WEBP o un PDF.';
  }
  if (file.size > PROOF_MAX_BYTES) {
    return 'El comprobante debe pesar 5 MB o menos.';
  }
  return null;
}

export interface PlanOrderValidationInput {
  plan: PublicPlan | null;
  accountType: string | null | undefined;
  periodMonths: number;
  proof: PlanProofFile | null | undefined;
  hasPendingPlanOrder: boolean;
}

export function validatePlanOrder(input: PlanOrderValidationInput): string | null {
  const { plan, accountType, periodMonths, proof, hasPendingPlanOrder } = input;
  if (!plan) {
    return 'Selecciona un plan.';
  }
  if (periodMonths < PLAN_PERIOD_MIN || periodMonths > PLAN_PERIOD_MAX) {
    return 'El periodo debe estar entre 1 y 12 meses.';
  }
  if (accountType !== 'INDEPENDENT' && accountType !== 'AGENCY') {
    return 'Solo las cuentas de anunciantes pueden contratar un plan.';
  }
  if (planAudience(plan) !== accountType) {
    const audienceLabel = accountType === 'AGENCY' ? 'agencia' : 'independiente';
    return `El plan ${plan.name} no corresponde a tu tipo de cuenta (${audienceLabel}).`;
  }
  if (plan.priceCop <= 0) {
    return 'El plan seleccionado no requiere pago.';
  }
  if (hasPendingPlanOrder) {
    return 'Ya tienes un pedido de plan pendiente de revisión.';
  }
  return validateProofFile(proof);
}
