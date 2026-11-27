import { describe, expect, it } from 'vitest';
import { validateAvailability, validateDoctor, validateLogin, validatePatient, validateRegistration } from '../utils/validators.js';

describe('validators', () => {
  it('requires email and password to log in', () => {
    expect(validateLogin({ email: '', password: '' })).toEqual({
      email: 'This field is required',
      password: 'This field is required',
    });
    expect(validateLogin({ email: 'bad', password: 'x' }).email).toBeDefined();
    expect(validateLogin({ email: 'a@b.com', password: 'x' })).toEqual({});
  });

  it('checks password strength and confirmation on registration', () => {
    const errors = validateRegistration({ fullName: 'Asha Rao', email: 'a@b.com', password: 'abc', confirmPassword: 'abd', role: 'DOCTOR' });
    expect(errors.password).toBeDefined();
    expect(errors.confirmPassword).toBe('Passwords do not match');
  });

  it('validates patient phone, blood group and future birth date', () => {
    const errors = validatePatient(
      { fullName: 'Asha Rao', dateOfBirth: '2030-01-01', gender: 'FEMALE', phone: '12345', email: 'x', bloodGroup: 'Z+' },
      '2026-11-22'
    );
    expect(errors.phone).toBeDefined();
    expect(errors.dateOfBirth).toBeDefined();
    expect(errors.email).toBeDefined();
    expect(errors.bloodGroup).toBeDefined();

    const ok = validatePatient(
      { fullName: 'Asha Rao', dateOfBirth: '1990-01-01', gender: 'FEMALE', phone: '9876543210', email: '', bloodGroup: 'O+' },
      '2026-11-22'
    );
    expect(ok).toEqual({});
  });

  it('validates doctor fee and experience', () => {
    const errors = validateDoctor({
      fullName: 'Dr. Asha Rao', specialization: 'ENT', qualification: 'MBBS', phone: '9876543210',
      email: 'asha@clinic.in', consultationFee: '-1', experienceYears: '2.5',
    });
    expect(errors.consultationFee).toBeDefined();
    expect(errors.experienceYears).toBeDefined();
  });

  it('requires working hours to fit at least one slot', () => {
    expect(validateAvailability({ dayOfWeek: 'MONDAY', startTime: '10:00', endTime: '09:00', slotDurationMinutes: '30' }).endTime)
      .toBe('End time must be after start time');
    expect(validateAvailability({ dayOfWeek: 'MONDAY', startTime: '10:00', endTime: '10:15', slotDurationMinutes: '30' }).endTime)
      .toBe('Working hours must fit at least one slot');
    expect(validateAvailability({ dayOfWeek: 'MONDAY', startTime: '09:00', endTime: '13:00', slotDurationMinutes: '30' })).toEqual({});
  });
});
