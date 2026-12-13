import { clearSession, getSession, setSession } from './session';
import type { AuthResponse, FieldIssue } from './types';

const BASE = (import.meta.env.VITE_API_URL ?? '') + '/api/v1';
const REFRESH_WINDOW_MS = 5 * 60 * 1000;

export class ApiError extends Error {
  status: number;
  code: string;
  fieldErrors: FieldIssue[];
  retryAfter?: number;

  constructor(status: number, code: string, message: string, fieldErrors: FieldIssue[] = [], retryAfter?: number) {
    super(message);
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
    this.retryAfter = retryAfter;
  }

  /** Message for the field with this name, or one nested under it (e.g. "testCases[0].input"). */
  fieldMessage(field: string): string | undefined {
    return this.fieldErrors.find((f) => f.field === field)?.message;
  }
}

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
  body?: unknown;
  /** Public GET that also works anonymously: if the token is rejected, retry without it. */
  publicGet?: boolean;
  signal?: AbortSignal;
}

let refreshing: Promise<void> | null = null;

/** Swap the token for a fresh one while the user is active, so a working session is not cut off mid-task. */
async function refreshIfNeeded(): Promise<void> {
  const s = getSession();
  if (!s.token || s.expiresAt - Date.now() > REFRESH_WINDOW_MS) return;
  if (!refreshing) {
    refreshing = (async () => {
      try {
        const res = await fetch(BASE + '/auth/refresh', {
          method: 'POST',
          headers: { Authorization: `Bearer ${s.token}` },
        });
        if (res.ok) setSession((await res.json()) as AuthResponse);
        else if (res.status === 401) clearSession('expired');
      } catch {
        /* network blip: the real request below will surface any problem */
      } finally {
        refreshing = null;
      }
    })();
  }
  await refreshing;
}

async function toApiError(res: Response): Promise<ApiError> {
  let code = 'HTTP_' + res.status;
  let message = res.statusText || 'Request failed';
  let fields: FieldIssue[] = [];
  try {
    const j = await res.json();
    code = j.code ?? code;
    message = j.message ?? message;
    fields = j.fieldErrors ?? [];
  } catch {
    /* not JSON (e.g. a proxy error page) */
  }
  const retry = res.headers.get('Retry-After');
  return new ApiError(res.status, code, message, fields, retry ? Number(retry) : undefined);
}

export async function request<T>(path: string, opts: RequestOptions = {}): Promise<T> {
  await refreshIfNeeded();
  const send = async (withToken: boolean): Promise<Response> => {
    const headers: Record<string, string> = {};
    const token = getSession().token;
    if (withToken && token) headers.Authorization = `Bearer ${token}`;
    if (opts.body !== undefined) headers['Content-Type'] = 'application/json';
    try {
      return await fetch(BASE + path, {
        method: opts.method ?? 'GET',
        headers,
        body: opts.body === undefined ? undefined : JSON.stringify(opts.body),
        signal: opts.signal,
      });
    } catch (e) {
      if (e instanceof DOMException && e.name === 'AbortError') throw e;
      throw new ApiError(0, 'NETWORK', "Can't reach the server. Check your connection and try again.");
    }
  };

  const hadToken = !!getSession().token;
  let res = await send(true);
  if (res.status === 401 && hadToken) {
    clearSession('expired');
    if (opts.publicGet) res = await send(false);
  }
  if (!res.ok) throw await toApiError(res);
  if (res.status === 204) return undefined as T;
  return (await res.json()) as T;
}
