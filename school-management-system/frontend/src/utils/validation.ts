import { z } from 'zod';

/**
 * Reusable zod rules. Form inputs always give us STRINGS, so numbers are
 * validated as strings and converted with Number() when the form is submitted.
 */
export const requiredText = (label: string, max = 100) =>
  z.string().trim().min(1, `${label} is required`).max(max, `${label} must be at most ${max} characters`);

export const optionalText = (max = 255) => z.string().trim().max(max, `At most ${max} characters`);

export const positiveInt = (label: string) =>
  z.string().trim().regex(/^[1-9]\d*$/, `${label} must be a positive whole number`);

export const optionalId = z.string();

export const money = (label: string) =>
  z.string().trim().regex(/^\d+(\.\d{1,2})?$/, `${label} must be an amount like 1500 or 1500.50`)
    .refine((v) => Number(v) > 0, `${label} must be greater than 0`);

export const phone = z.string().trim().regex(/^[0-9+()\- ]{7,20}$/, 'Invalid phone number');

export const optionalPhone = z.string().trim().regex(/^([0-9+()\- ]{7,20})?$/, 'Invalid phone number');

export const optionalEmail = z.string().trim().refine((v) => v === '' || z.email().safeParse(v).success, 'Invalid email');

export const isoDate = (label: string) => z.string().regex(/^\d{4}-\d{2}-\d{2}$/, `${label} is required`);

export const toNumber = (v: string) => (v === '' ? undefined : Number(v));

export const moneyOrZero = (label: string) =>
  z.string().trim().regex(/^\d+(\.\d{1,2})?$/, `${label} must be an amount like 1500 or 1500.50`);
