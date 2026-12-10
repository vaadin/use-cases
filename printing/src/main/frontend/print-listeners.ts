/**
 * Window listeners that outlive the view that added them, kept under a key of
 * the view's own so that it can remove them when it is detached.
 */
const controllers = new Map<string, AbortController>();

/**
 * Removes the listeners registered under the key before, and returns the
 * signal to register the new ones with.
 */
export function listenerSignal(key: string): AbortSignal {
  controllers.get(key)?.abort();
  const controller = new AbortController();
  controllers.set(key, controller);
  return controller.signal;
}

/** Removes the listeners registered under the key. */
export function abortListeners(key: string): void {
  controllers.get(key)?.abort();
  controllers.delete(key);
}
