import { emptyToUndefined, formatMoney, humanize } from './format';

describe('format utils', () => {
  it('humanizes enum names', () => {
    expect(humanize('PARTIALLY_PAID')).toBe('Partially paid');
    expect(humanize(null)).toBe('-');
  });

  it('formats money in rupees', () => {
    expect(formatMoney(1500.5)).toContain('1,500.5');
    expect(formatMoney(null)).toBe('-');
  });

  it('turns empty strings into undefined so they are not sent to the API', () => {
    expect(emptyToUndefined({ a: '', b: 'x', c: 0 })).toEqual({ a: undefined, b: 'x', c: 0 });
  });
});
