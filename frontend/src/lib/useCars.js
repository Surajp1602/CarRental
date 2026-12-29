import { useCallback, useEffect, useState } from 'react';
import { findCars } from './api.js';
import { daysBetween } from './format.js';

/**
 * Loads the cars that are free for the whole period. While a new search runs, the previous cars stay,
 * so the page does not jump. status is "loading", "ready" or "error".
 */
export function useCars({ start, end, brand = '', maxPrice = '' }) {
  const [state, setState] = useState({ status: 'loading', cars: null, error: '' });
  const [attempt, setAttempt] = useState(0);
  const reload = useCallback(() => setAttempt((n) => n + 1), []);

  useEffect(() => {
    const controller = new AbortController();
    setState((previous) => ({ ...previous, status: 'loading' }));
    findCars({ brand, maxPrice, startDate: start, days: daysBetween(start, end) }, controller.signal)
      .then((cars) => setState({ status: 'ready', cars, error: '' }))
      .catch((error) => {
        if (error.name !== 'AbortError') setState({ status: 'error', cars: null, error: error.message });
      });
    return () => controller.abort(); // a newer search replaces this one
  }, [start, end, brand, maxPrice, attempt]);

  return { ...state, reload };
}
