import { useEffect } from 'react';
import type { ReactNode } from 'react';
import { isAuthor, useSession } from '../api/session';
import { navigate, useLocation } from '../router';
import { EmptyState, Spinner } from './ui';

/** Sends visitors (and users whose session expired) to sign-in, then back here afterwards. */
export function RequireAuth({ children, role }: { children: ReactNode; role?: 'author' | 'admin' }) {
  const { user, expired } = useSession();
  const { path, search } = useLocation();
  const here = path + (search.toString() ? `?${search.toString()}` : '');

  useEffect(() => {
    if (!user) {
      navigate(`/signin?next=${encodeURIComponent(here)}${expired ? '&expired=1' : ''}`, { replace: true });
    }
  }, [user, expired, here]);

  if (!user) return <Spinner label="Redirecting to sign in" />;
  if (role === 'author' && !isAuthor(user)) {
    return <EmptyState title="Authors only">Your account does not have permission to edit content.</EmptyState>;
  }
  if (role === 'admin' && user.role !== 'ADMIN') {
    return <EmptyState title="Admins only">Your account does not have permission to manage users.</EmptyState>;
  }
  return <>{children}</>;
}
