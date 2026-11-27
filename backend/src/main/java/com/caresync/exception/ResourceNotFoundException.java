package com.caresync.exception;

/** Thrown when a requested record does not exist -> HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }

    /** Example: new ResourceNotFoundException("Patient", 7) -> "Patient not found with id 7" */
    public ResourceNotFoundException(String resourceName, Object id) {
        super(resourceName + " not found with id " + id);
    }
}
