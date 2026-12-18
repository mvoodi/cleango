import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { authApi } from '@/api/auth';
import { profileApi } from '@/api/account';
import type { Profile, Role, TokenResponse } from '@/api/types';
import { session } from './session';

interface AuthState {
  /** Undefined while the profile loads after a reload. */
  profile: Profile | null | undefined;
  signedIn: boolean;
  hasRole: (role: Role) => boolean;
  login: (login: string, password: string) => Promise<void>;
  acceptTokens: (tokens: TokenResponse) => void;
  logout: () => void;
  reloadProfile: () => void;
}

const AuthContext = createContext<AuthState | null>(null);

/** Holds the signed-in user. Roles come from the server on every request, so they stay current. */
export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [tokens, setTokens] = useState<TokenResponse | null>(session.tokens);

  useEffect(() => session.subscribe(setTokens), []);

  const profileQuery = useQuery({
    queryKey: ['me'],
    queryFn: profileApi.get,
    enabled: tokens !== null,
    staleTime: 60_000,
  });

  const acceptTokens = useCallback((next: TokenResponse) => {
    session.save(next);
    queryClient.invalidateQueries({ queryKey: ['me'] });
  }, [queryClient]);

  const login = useCallback(async (login: string, password: string) => {
    acceptTokens(await authApi.login(login, password));
  }, [acceptTokens]);

  const logout = useCallback(() => {
    session.clear();
    queryClient.clear();
  }, [queryClient]);

  const value = useMemo<AuthState>(() => {
    const profile = tokens === null ? null : profileQuery.data;
    return {
      profile,
      signedIn: tokens !== null,
      hasRole: (role) => profile?.roles.includes(role) ?? false,
      login,
      acceptTokens,
      logout,
      reloadProfile: () => queryClient.invalidateQueries({ queryKey: ['me'] }),
    };
  }, [tokens, profileQuery.data, login, acceptTokens, logout, queryClient]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return context;
}
