/**
 * Turns any Axios error into one readable sentence for the UI.
 * Uses the backend's ErrorResponse.message when available.
 */
export function getErrorMessage(error, fallback = 'Something went wrong. Please try again.') {
  if (error?.response?.data?.message) {
    return error.response.data.message;
  }
  if (error?.code === 'ECONNABORTED') {
    return 'The server took too long to respond. Please try again.';
  }
  if (error?.request && !error?.response) {
    return 'Cannot reach the CareSync server. Make sure the backend is running on port 8080.';
  }
  return fallback;
}

/** Per-field validation messages sent by the backend, e.g. { email: "must be a valid email address" }. */
export function getFieldErrors(error) {
  return error?.response?.data?.fieldErrors || {};
}
