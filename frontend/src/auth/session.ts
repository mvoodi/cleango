import type { TokenResponse } from '@/api/types';

/**
 * Keeps the token pair in localStorage so that a reload does not sign the user out.
 * Listeners learn about sign-in and sign-out, including from other tabs.
 */
const STORAGE_KEY = 'cleango.session';

type Listener = (tokens: TokenResponse | null) => void;
const listeners = new Set<Listener>();

function read(): TokenResponse | null {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    return raw ? (JSON.parse(raw) as TokenResponse) : null;
  } catch {
    return null;
  }
}

let current: TokenResponse | null = read();

window.addEventListener('storage', (event) => {
  if (event.key === STORAGE_KEY) {
    current = read();
    listeners.forEach((listener) => listener(current));
  }
});

export const session = {
  get tokens(): TokenResponse | null {
    return current;
  },

  save(tokens: TokenResponse): void {
    current = tokens;
    localStorage.setItem(STORAGE_KEY, JSON.stringify(tokens));
    listeners.forEach((listener) => listener(tokens));
  },

  clear(): void {
    current = null;
    localStorage.removeItem(STORAGE_KEY);
    listeners.forEach((listener) => listener(null));
  },

  subscribe(listener: Listener): () => void {
    listeners.add(listener);
    return () => listeners.delete(listener);
  },
};
