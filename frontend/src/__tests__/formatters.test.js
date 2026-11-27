import { describe, expect, it } from 'vitest';
import { calculateAge, formatCurrency, formatTime, initials, parseISODate, titleCase, toISODate } from '../utils/formatters.js';

describe('formatters', () => {
  it('formats a local date as YYYY-MM-DD', () => {
    expect(toISODate(new Date(2026, 0, 5))).toBe('2026-01-05');
  });

  it('parses an ISO date as a local date', () => {
    const d = parseISODate('2026-11-22');
    expect(d.getFullYear()).toBe(2026);
    expect(d.getMonth()).toBe(10);
    expect(d.getDate()).toBe(22);
  });

  it('calculates age in completed years', () => {
    const today = new Date(2026, 10, 22);
    expect(calculateAge('1990-11-22', today)).toBe(36);
    expect(calculateAge('1990-11-23', today)).toBe(35);
  });

  it('formats 24h time as 12h time', () => {
    expect(formatTime('09:05')).toBe('9:05 am');
    expect(formatTime('12:30')).toBe('12:30 pm');
    expect(formatTime('00:15')).toBe('12:15 am');
    expect(formatTime('17:00')).toBe('5:00 pm');
  });

  it('formats rupees with Indian grouping', () => {
    expect(formatCurrency(1200)).toContain('1,200');
    expect(formatCurrency(null)).toBe('—');
  });

  it('builds initials without the Dr. prefix', () => {
    expect(initials('Dr. Arjun Mehta')).toBe('AM');
    expect(initials('Ravi Kumar')).toBe('RK');
  });

  it('title-cases enum values', () => {
    expect(titleCase('SCHEDULED')).toBe('Scheduled');
  });
});
