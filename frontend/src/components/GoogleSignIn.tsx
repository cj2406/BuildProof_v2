import { useEffect, useRef, useState } from 'react';
import { api } from '../api/endpoints';
import { ApiError } from '../api/client';
import { setSession } from '../api/session';
import { Alert } from './ui';

const CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID;
const DEV_LOGIN = import.meta.env.VITE_DEV_LOGIN === 'true';

interface GoogleId {
  initialize: (cfg: { client_id: string; callback: (r: { credential: string }) => void }) => void;
  renderButton: (el: HTMLElement, opts: Record<string, unknown>) => void;
}
declare global {
  interface Window {
    google?: { accounts: { id: GoogleId } };
  }
}

let scriptPromise: Promise<void> | null = null;
function loadGoogleScript(): Promise<void> {
  if (window.google?.accounts?.id) return Promise.resolve();
  if (!scriptPromise) {
    scriptPromise = new Promise((resolve, reject) => {
      const s = document.createElement('script');
      s.src = 'https://accounts.google.com/gsi/client';
      s.async = true;
      s.onload = () => resolve();
      s.onerror = () => {
        scriptPromise = null;
        reject(new Error('Could not load Google sign-in'));
      };
      document.head.appendChild(s);
    });
  }
  return scriptPromise;
}

/** "Sign in with Google" button (FR-01). Sends Google's ID token to our backend in exchange for a JWT. */
export function GoogleSignIn({ onDone }: { onDone: () => void }) {
  const holder = useRef<HTMLDivElement>(null);
  const [error, setError] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);
  const doneRef = useRef(onDone);
  doneRef.current = onDone;
  const busyRef = useRef(false);

  useEffect(() => {
    if (!CLIENT_ID) return;
    let cancelled = false;
    loadGoogleScript()
      .then(() => {
        if (cancelled || !holder.current || !window.google) return;
        window.google.accounts.id.initialize({
          client_id: CLIENT_ID,
          callback: async (resp) => {
            if (busyRef.current) return; // ignore double callbacks
            busyRef.current = true;
            setBusy(true);
            setError(null);
            try {
              setSession(await api.signInWithGoogle(resp.credential));
              doneRef.current();
            } catch (e) {
              setError(e instanceof ApiError ? e.message : 'Sign-in failed. Please try again.');
            } finally {
              busyRef.current = false;
              setBusy(false);
            }
          },
        });
        window.google.accounts.id.renderButton(holder.current, {
          theme: 'outline',
          size: 'large',
          text: 'signin_with',
          shape: 'pill',
          width: 280,
        });
      })
      .catch((e: Error) => !cancelled && setError(e.message));
    return () => {
      cancelled = true;
    };
  }, []);

  return (
    <div className="signin-box">
      {CLIENT_ID ? (
        <div ref={holder} aria-label="Sign in with Google" className="google-btn" />
      ) : (
        <Alert kind="warn">
          Google sign-in is not configured. Set <code>VITE_GOOGLE_CLIENT_ID</code> in <code>frontend/.env</code>.
        </Alert>
      )}
      {busy && <p className="muted" role="status">Signing you in…</p>}
      {error && <Alert kind="error">{error}</Alert>}
      {DEV_LOGIN && <DevLogin onDone={onDone} />}
    </div>
  );
}

function DevLogin({ onDone }: { onDone: () => void }) {
  const [email, setEmail] = useState('');
  const [error, setError] = useState<string | null>(null);
  return (
    <form
      className="dev-login"
      onSubmit={async (e) => {
        e.preventDefault();
        setError(null);
        try {
          setSession(await api.devLogin(email));
          onDone();
        } catch (err) {
          setError(err instanceof ApiError ? err.message : 'Failed');
        }
      }}
    >
      <p className="muted small">Development only: sign in as any email</p>
      <label htmlFor="dev-email" className="sr-only">Email</label>
      <input id="dev-email" type="email" required placeholder="you@example.com" value={email} onChange={(e) => setEmail(e.target.value)} />
      <button className="btn btn-secondary" type="submit">Dev sign in</button>
      {error && <Alert kind="error">{error}</Alert>}
    </form>
  );
}
