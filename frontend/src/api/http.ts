import { session } from '@/auth/session';
import type { TokenResponse } from './types';

/** An error answer of the API in the RFC 9457 format, with field errors for forms. */
export class ApiError extends Error {
  readonly status: number;
  readonly code?: string;
  readonly fields: Record<string, string>;
  readonly body: Record<string, unknown>;

  constructor(status: number, body: Record<string, unknown>) {
    super(typeof body.detail === 'string' ? body.detail : 'Что-то пошло не так. Попробуйте ещё раз.');
    this.status = status;
    this.code = typeof body.code === 'string' ? body.code : undefined;
    this.fields = (body.fields as Record<string, string>) ?? {};
    this.body = body;
  }
}

type Method = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE';
type Query = Record<string, string | number | boolean | undefined | null | string[]>;

let refreshing: Promise<boolean> | null = null;

/** Exchanges the refresh token once, even when several requests got 401 at the same time. */
function refreshTokens(): Promise<boolean> {
  const refreshToken = session.tokens?.refreshToken;
  if (!refreshToken) {
    return Promise.resolve(false);
  }
  refreshing ??= fetch('/api/auth/refresh', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ refreshToken }),
  })
    .then(async (response) => {
      if (!response.ok) {
        session.clear();
        return false;
      }
      session.save((await response.json()) as TokenResponse);
      return true;
    })
    .catch(() => false)
    .finally(() => {
      refreshing = null;
    });
  return refreshing;
}

function buildUrl(path: string, query?: Query): string {
  if (!query) {
    return path;
  }
  const params = new URLSearchParams();
  Object.entries(query).forEach(([key, value]) => {
    if (value === undefined || value === null || value === '') {
      return;
    }
    if (Array.isArray(value)) {
      value.forEach((item) => params.append(key, item));
    } else {
      params.append(key, String(value));
    }
  });
  const text = params.toString();
  return text ? `${path}?${text}` : path;
}

async function send<T>(method: Method, path: string, body?: unknown, query?: Query, retry = true): Promise<T> {
  const headers: Record<string, string> = {};
  const token = session.tokens?.accessToken;
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  const isForm = body instanceof FormData;
  if (body !== undefined && !isForm) {
    headers['Content-Type'] = 'application/json';
  }
  const response = await fetch(buildUrl(path, query), {
    method,
    headers,
    body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
  });

  if (response.status === 401 && retry && token && (await refreshTokens())) {
    return send<T>(method, path, body, query, false);
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => ({}));
    throw new ApiError(response.status, problem as Record<string, unknown>);
  }
  if (response.status === 204 || response.headers.get('Content-Length') === '0') {
    return undefined as T;
  }
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

export const http = {
  get: <T>(path: string, query?: Query) => send<T>('GET', path, undefined, query),
  post: <T>(path: string, body?: unknown, query?: Query) => send<T>('POST', path, body, query),
  put: <T>(path: string, body?: unknown) => send<T>('PUT', path, body),
  patch: <T>(path: string, body?: unknown) => send<T>('PATCH', path, body),
  delete: <T>(path: string) => send<T>('DELETE', path),
};

/** Returns null instead of throwing when the resource does not exist yet (404). */
export async function orNull<T>(request: Promise<T>): Promise<T | null> {
  try {
    return await request;
  } catch (error) {
    if (error instanceof ApiError && error.status === 404) {
      return null;
    }
    throw error;
  }
}
