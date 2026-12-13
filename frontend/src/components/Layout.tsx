import { useState } from 'react';
import type { ReactNode } from 'react';
import { clearSession, isAuthor, useSession } from '../api/session';
import { Link, navigate, useLocation } from '../router';

function Avatar({ name, url }: { name: string; url: string | null }) {
  const [broken, setBroken] = useState(false);
  const initials = name.split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0]?.toUpperCase()).join('') || '?';
  return url && !broken ? (
    <img className="avatar" src={url} alt="" referrerPolicy="no-referrer" onError={() => setBroken(true)} />
  ) : (
    <span className="avatar avatar-fallback" aria-hidden="true">{initials}</span>
  );
}

export function Layout({ children }: { children: ReactNode }) {
  const { user } = useSession();
  const { path } = useLocation();
  const nav = (to: string, label: string) => (
    <Link to={to} className={path === to || (to !== '/' && path.startsWith(to + '/')) ? 'nav-link active' : 'nav-link'} aria-current={path === to ? 'page' : undefined}>
      {label}
    </Link>
  );
  return (
    <>
      <a className="skip-link" href="#main" onClick={(e) => { e.preventDefault(); document.getElementById('main')?.focus(); }}>
        Skip to content
      </a>
      <header className="site-header">
        <div className="container header-row">
          <Link to="/" className="brand" aria-label="BuildProof home">
            <span className="brand-mark" aria-hidden="true">B</span>
            BuildProof
          </Link>
          <nav className="main-nav" aria-label="Main">
            {nav('/tracks', 'Tracks')}
            {user && nav('/progress', 'My progress')}
            {isAuthor(user) && nav('/author', 'Author')}
          </nav>
          <div className="header-user">
            {user ? (
              <>
                <span className="user-chip">
                  <Avatar name={user.name} url={user.pictureUrl} />
                  <span className="user-name">{user.name}</span>
                </span>
                <button type="button" className="btn btn-ghost" onClick={() => { clearSession(); navigate('/'); }}>
                  Sign out
                </button>
              </>
            ) : (
              <Link to="/signin" className="btn">Sign in</Link>
            )}
          </div>
        </div>
      </header>
      <main id="main" tabIndex={-1} className="container main">
        {children}
      </main>
      <footer className="site-footer">
        <div className="container">BuildProof · prove it by building it</div>
      </footer>
    </>
  );
}
