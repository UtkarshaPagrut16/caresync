/**
 * Client-side validation. The same rules are enforced again by the backend (Bean Validation),
 * so the browser gives instant feedback and the server stays the final authority.
 */
export const PATTERNS = {
  phone: /^[6-9]\d{9}$/,
  email: /^[^\s@]+@[^\s@]+\.[^\s@]+$/,
  password: /^(?=.*[A-Za-z])(?=.*\d).{8,64}$/,
  personName: /^[A-Za-z][A-Za-z .'-]{1,99}$/,
  bloodGroup: /^(A|B|AB|O)[+-]$/,
};

export const MESSAGES = {
  required: 'This field is required',
  phone: 'Enter a valid 10-digit mobile number starting with 6-9',
  email: 'Enter a valid email address',
  password: 'Use 8-64 characters with at least one letter and one number',
  personName: 'Use letters, spaces, dots, apostrophes or hyphens only',
};

function isBlank(value) {
  return value === undefined || value === null || String(value).trim() === '';
}

export function validateLogin(values) {
  const errors = {};
  if (isBlank(values.email)) errors.email = MESSAGES.required;
  else if (!PATTERNS.email.test(values.email.trim())) errors.email = MESSAGES.email;
  if (isBlank(values.password)) errors.password = MESSAGES.required;
  return errors;
}

export function validateRegistration(values) {
  const errors = {};
  if (isBlank(values.fullName)) errors.fullName = MESSAGES.required;
  else if (!PATTERNS.personName.test(values.fullName.trim())) errors.fullName = MESSAGES.personName;
  if (isBlank(values.email)) errors.email = MESSAGES.required;
  else if (!PATTERNS.email.test(values.email.trim())) errors.email = MESSAGES.email;
  if (isBlank(values.password)) errors.password = MESSAGES.required;
  else if (!PATTERNS.password.test(values.password)) errors.password = MESSAGES.password;
  if (values.confirmPassword !== undefined && values.confirmPassword !== values.password) {
    errors.confirmPassword = 'Passwords do not match';
  }
  if (isBlank(values.role)) errors.role = MESSAGES.required;
  return errors;
}

export function validatePatient(values, todayIso) {
  const errors = {};
  if (isBlank(values.fullName)) errors.fullName = MESSAGES.required;
  else if (!PATTERNS.personName.test(values.fullName.trim())) errors.fullName = MESSAGES.personName;
  if (isBlank(values.dateOfBirth)) errors.dateOfBirth = MESSAGES.required;
  else if (values.dateOfBirth >= todayIso) errors.dateOfBirth = 'Date of birth must be in the past';
  if (isBlank(values.gender)) errors.gender = MESSAGES.required;
  if (isBlank(values.phone)) errors.phone = MESSAGES.required;
  else if (!PATTERNS.phone.test(values.phone.trim())) errors.phone = MESSAGES.phone;
  if (!isBlank(values.email) && !PATTERNS.email.test(values.email.trim())) errors.email = MESSAGES.email;
  if (!isBlank(values.bloodGroup) && !PATTERNS.bloodGroup.test(values.bloodGroup)) {
    errors.bloodGroup = 'Select a valid blood group';
  }
  if (!isBlank(values.address) && values.address.length > 255) errors.address = 'Maximum 255 characters';
  return errors;
}

export function validateDoctor(values) {
  const errors = {};
  if (isBlank(values.fullName)) errors.fullName = MESSAGES.required;
  else if (!PATTERNS.personName.test(values.fullName.trim())) errors.fullName = MESSAGES.personName;
  if (isBlank(values.specialization)) errors.specialization = MESSAGES.required;
  if (isBlank(values.qualification)) errors.qualification = MESSAGES.required;
  if (isBlank(values.phone)) errors.phone = MESSAGES.required;
  else if (!PATTERNS.phone.test(values.phone.trim())) errors.phone = MESSAGES.phone;
  if (isBlank(values.email)) errors.email = MESSAGES.required;
  else if (!PATTERNS.email.test(values.email.trim())) errors.email = MESSAGES.email;
  if (isBlank(values.consultationFee)) errors.consultationFee = MESSAGES.required;
  else if (Number.isNaN(Number(values.consultationFee)) || Number(values.consultationFee) < 0) {
    errors.consultationFee = 'Enter a fee of 0 or more';
  }
  if (isBlank(values.experienceYears)) errors.experienceYears = MESSAGES.required;
  else {
    const years = Number(values.experienceYears);
    if (!Number.isInteger(years) || years < 0 || years > 60) errors.experienceYears = 'Enter whole years between 0 and 60';
  }
  return errors;
}

export function validateAvailability(values) {
  const errors = {};
  if (isBlank(values.dayOfWeek)) errors.dayOfWeek = MESSAGES.required;
  if (isBlank(values.startTime)) errors.startTime = MESSAGES.required;
  if (isBlank(values.endTime)) errors.endTime = MESSAGES.required;
  if (isBlank(values.slotDurationMinutes)) errors.slotDurationMinutes = MESSAGES.required;
  if (!errors.startTime && !errors.endTime) {
    if (values.endTime <= values.startTime) errors.endTime = 'End time must be after start time';
    else {
      const [sh, sm] = values.startTime.split(':').map(Number);
      const [eh, em] = values.endTime.split(':').map(Number);
      const minutes = eh * 60 + em - (sh * 60 + sm);
      if (minutes < Number(values.slotDurationMinutes)) {
        errors.endTime = 'Working hours must fit at least one slot';
      }
    }
  }
  return errors;
}

export function validateMedicalRecord(values) {
  const errors = {};
  if (isBlank(values.symptoms)) errors.symptoms = MESSAGES.required;
  if (isBlank(values.diagnosis)) errors.diagnosis = MESSAGES.required;
  else if (values.diagnosis.length > 500) errors.diagnosis = 'Maximum 500 characters';
  return errors;
}

export function validateNewUser(values) {
  const errors = validateRegistration(values);
  if (values.role === 'DOCTOR' && isBlank(values.doctorId)) {
    errors.doctorId = 'Select the doctor profile for this account';
  }
  return errors;
}
