import type { ReactNode } from 'react';
import { Navigate, useLocation } from 'react-router-dom';
import { useAuth } from '@/auth/AuthProvider';
import { canOrder } from '@/auth/access';
import type { Role } from '@/api/types';
import { EmptyState, Loader } from '@/ui/Layout';
import { ru } from '@/i18n/ru';

export function RequireAuth({ children }: { children: ReactNode }) {
  const { signedIn } = useAuth();
  const location = useLocation();
  if (!signedIn) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }
  return children;
}

export function RequireRole({ roles, children }: { roles: Role[]; children: ReactNode }) {
  const { profile } = useAuth();
  if (profile === undefined) {
    return <Loader />;
  }
  if (!profile || !roles.some((role) => profile.roles.includes(role))) {
    return <EmptyState text={ru.forbidden} />;
  }
  return children;
}

/** Pages of the "Клиент" section: closed to companies and staff. */
export function RequireOrdering({ children }: { children: ReactNode }) {
  const { profile } = useAuth();
  if (profile === undefined) {
    return <Loader />;
  }
  return profile && canOrder(profile.roles) ? children : <EmptyState text={ru.forbidden} />;
}
