import { money, optionalEmail, phone, positiveInt } from './validation';

describe('validation rules', () => {
  it('money accepts up to two decimals and rejects zero', () => {
    expect(money('Amount').safeParse('1500.50').success).toBe(true);
    expect(money('Amount').safeParse('1500.555').success).toBe(false);
    expect(money('Amount').safeParse('0').success).toBe(false);
  });

  it('positiveInt rejects 0, negatives and decimals', () => {
    expect(positiveInt('Roll').safeParse('12').success).toBe(true);
    ['0', '-1', '1.5', 'abc'].forEach((v) => expect(positiveInt('Roll').safeParse(v).success).toBe(false));
  });

  it('phone matches the backend pattern', () => {
    expect(phone.safeParse('+91 98765-43210').success).toBe(true);
    expect(phone.safeParse('12').success).toBe(false);
  });

  it('optional email allows blank', () => {
    expect(optionalEmail.safeParse('').success).toBe(true);
    expect(optionalEmail.safeParse('bad').success).toBe(false);
  });
});
