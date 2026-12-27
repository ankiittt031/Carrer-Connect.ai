import { describe, expect, it } from 'vitest';
import { formatEnumLabel, formatFileSize, formatSalaryRange, getInitials } from '../lib/utils';

describe('utility formatters', () => {
  it('formats INR salary ranges in LPA', () => {
    expect(formatSalaryRange(1200000, 1800000, 'INR')).toBe('₹12L – ₹18L');
    expect(formatSalaryRange(undefined, undefined)).toBe('Not disclosed');
  });

  it('formats enum labels cleanly', () => {
    expect(formatEnumLabel('INTERVIEW_SCHEDULED')).toBe('Interview Scheduled');
    expect(formatEnumLabel('FULL_TIME')).toBe('Full Time');
  });

  it('formats file sizes', () => {
    expect(formatFileSize(512)).toBe('512 B');
    expect(formatFileSize(2048)).toBe('2.0 KB');
  });

  it('computes initials', () => {
    expect(getInitials('Aarav Sharma')).toBe('AS');
  });
});
