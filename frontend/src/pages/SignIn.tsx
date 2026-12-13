import { useEffect } from 'react';
import { acknowledgeExpired, useSession } from '../api/session';
import { Alert } from '../components/ui';
import { GoogleSignIn } from '../components/GoogleSignIn';
import { useTitle } from '../hooks';
import { navigate, useLocation } from '../router';

function safeNext(next: string | null): string {
  // only allow in-app paths
  return next && next.startsWith('/') && !next.startsWith('//') ? next : '/tracks';
}

export function SignIn() {
  useTitle('Sign in');
  const { user } = useSession();
  const { search } = useLocation();
  const next = safeNext(search.get('next'));
  const expired = search.get('expired') === '1';

  useEffect(() => {
    if (user) navigate(next, { replace: true });
  }, [user, next]);
  useEffect(() => () => acknowledgeExpired(), []);

  return (
    <section className="narrow">
      <h1>Sign in</h1>
      {expired && (
        <Alert kind="warn">Your session expired. Sign in again to carry on. Any code you were writing is still saved in this browser.</Alert>
      )}
      <p className="muted">BuildProof uses your Google account. We only read your name, email and picture.</p>
      <GoogleSignIn onDone={() => navigate(next, { replace: true })} />
    </section>
  );
}
