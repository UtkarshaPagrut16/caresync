import { useEffect, useState } from 'react';

/** Returns the value only after it stopped changing for `delay` ms (avoids an API call per keystroke). */
export function useDebounce(value, delay = 350) {
  const [debounced, setDebounced] = useState(value);
  useEffect(() => {
    const timer = setTimeout(() => setDebounced(value), delay);
    return () => clearTimeout(timer);
  }, [value, delay]);
  return debounced;
}
