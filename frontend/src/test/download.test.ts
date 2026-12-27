import { describe, expect, it } from 'vitest';
import { isSafeHttpUrl } from '../lib/download';

describe('URL sanitization helper', () => {
  it('allows http and https URLs', () => {
    expect(isSafeHttpUrl('https://github.com/careerconnect')).toBe(true);
    expect(isSafeHttpUrl('http://localhost:8080/health')).toBe(true);
  });

  it('rejects dangerous schemes and malformed URLs', () => {
    expect(isSafeHttpUrl('javascript:alert(1)')).toBe(false);
    expect(isSafeHttpUrl('data:text/html,<script>alert(1)</script>')).toBe(false);
    expect(isSafeHttpUrl('not a url')).toBe(false);
    expect(isSafeHttpUrl(undefined)).toBe(false);
  });
});
