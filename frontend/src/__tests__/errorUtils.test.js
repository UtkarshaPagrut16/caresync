import { describe, expect, it } from 'vitest';
import { getErrorMessage, getFieldErrors } from '../utils/errorUtils.js';

describe('errorUtils', () => {
  it('uses the backend message when present', () => {
    const error = { response: { status: 409, data: { message: 'Dr. Mehta already has an appointment' } } };
    expect(getErrorMessage(error)).toBe('Dr. Mehta already has an appointment');
  });

  it('explains when the server cannot be reached', () => {
    expect(getErrorMessage({ request: {} })).toContain('Cannot reach the CareSync server');
  });

  it('returns field errors or an empty object', () => {
    expect(getFieldErrors({ response: { data: { fieldErrors: { phone: 'invalid' } } } })).toEqual({ phone: 'invalid' });
    expect(getFieldErrors({})).toEqual({});
  });
});
