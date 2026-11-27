package com.caresync.service;

/** Small helpers for cleaning user input before saving it. */
final class InputNormalizer {

    private InputNormalizer() {
    }

    /** Trims text; returns null for null or blank values. */
    static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    /** Trims and collapses repeated spaces ("  Ravi   Kumar " -> "Ravi Kumar"). */
    static String cleanName(String value) {
        String trimmed = trimToNull(value);
        return trimmed == null ? null : trimmed.replaceAll("\\s+", " ");
    }

    static String normalizeEmail(String value) {
        String trimmed = trimToNull(value);
        return trimmed == null ? null : trimmed.toLowerCase();
    }
}
