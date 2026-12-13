import { useSyncExternalStore } from 'react';
import type { AuthResponse, User } from './types';

const KEY = 'bp.session';

interface Stored {
  token: string;
  expiresAt: number; // epoch ms
  user: User;
}

export interface SessionState {
  token: string | null;
  expiresAt: number;
  user: User | null;
  /** Set when a request found the token expired, so the sign-in page can explain what happened. */
  expired: boolean;
}

function load(): SessionState {
  try {
    const raw = localStorage.getItem(KEY);
    if (raw) {
      const s = JSON.parse(raw) as Stored;
      if (s.token && s.user && s.expiresAt > Date.now()) {
        return { token: s.token, expiresAt: s.expiresAt, user: s.user, expired: false };
      }
    }
  } catch {
    /* storage unavailable or corrupt: behave as signed out */
  }
  return { token: null, expiresAt: 0, user: null, expired: false };
}

let state: SessionState = load();
const listeners = new Set<() => void>();

function emit() {
  listeners.forEach((l) => l());
}

function persist() {
  try {
    if (state.token && state.user) {
      const s: Stored = { token: state.token, expiresAt: state.expiresAt, user: state.user };
      localStorage.setItem(KEY, JSON.stringify(s));
    } else {
      localStorage.removeItem(KEY);
    }
  } catch {
    /* ignore */
  }
}

export function getSession(): SessionState {
  return state;
}

export function setSession(auth: AuthResponse): void {
  state = {
    token: auth.accessToken,
    expiresAt: Date.now() + auth.expiresIn * 1000,
    user: auth.user,
    expired: false,
  };
  persist();
  emit();
}

export function clearSession(reason?: 'expired'): void {
  state = { token: null, expiresAt: 0, user: null, expired: reason === 'expired' };
  persist();
  emit();
}

export function acknowledgeExpired(): void {
  if (state.expired) {
    state = { ...state, expired: false };
    emit();
  }
}

export function subscribe(listener: () => void): () => void {
  listeners.add(listener);
  return () => listeners.delete(listener);
}

export function useSession(): SessionState {
  return useSyncExternalStore(subscribe, getSession, getSession);
}

export function isAuthor(user: User | null): boolean {
  return user?.role === 'AUTHOR' || user?.role === 'ADMIN';
}

// Another tab signing in or out should be reflected here too.
if (typeof window !== 'undefined') {
  window.addEventListener('storage', (e) => {
    if (e.key === KEY) {
      state = load();
      emit();
    }
  });
}
