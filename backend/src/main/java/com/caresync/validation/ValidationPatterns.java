package com.caresync.validation;

/** Shared regular expressions so every DTO validates the same way. */
public final class ValidationPatterns {

    private ValidationPatterns() {
    }

    /** Indian mobile number: 10 digits starting with 6, 7, 8 or 9. */
    public static final String PHONE = "^[6-9]\\d{9}$";
    public static final String PHONE_MESSAGE = "must be a valid 10-digit mobile number starting with 6-9";

    /** A+, A-, B+, B-, AB+, AB-, O+, O- */
    public static final String BLOOD_GROUP = "^(A|B|AB|O)[+-]$";
    public static final String BLOOD_GROUP_MESSAGE = "must be one of A+, A-, B+, B-, AB+, AB-, O+, O-";

    /** 8-64 characters with at least one letter and one digit. */
    public static final String PASSWORD = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$";
    public static final String PASSWORD_MESSAGE = "must be 8-64 characters and contain at least one letter and one number";

    /** Letters, spaces, dots, apostrophes and hyphens (e.g. "Dr. Anil D'Souza"). */
    public static final String PERSON_NAME = "^[A-Za-z][A-Za-z .'-]{1,99}$";
    public static final String PERSON_NAME_MESSAGE = "must contain only letters, spaces, dots, apostrophes or hyphens";
}
