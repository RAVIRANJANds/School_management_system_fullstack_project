import { useCallback, useEffect, useRef, useState, type DependencyList } from 'react';
import { getErrorMessage } from '../utils/errors';

/**
 * Small data-loading hook: runs `fn` when deps change and gives back
 * { data, loading, error, reload }. Ignores results of outdated calls.
 */
export function useAsync<T>(fn: () => Promise<T>, deps: DependencyList) {
  const [data, setData] = useState<T | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const callId = useRef(0);

  // eslint-disable-next-line react-hooks/exhaustive-deps
  const run = useCallback(fn, deps);

  const reload = useCallback(() => {
    const id = ++callId.current;
    setLoading(true);
    setError(null);
    run()
      .then((result) => id === callId.current && setData(result))
      .catch((e) => id === callId.current && setError(getErrorMessage(e)))
      .finally(() => id === callId.current && setLoading(false));
  }, [run]);

  useEffect(reload, [reload]);

  return { data, loading, error, reload, setData };
}
