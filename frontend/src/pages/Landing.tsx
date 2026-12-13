import { api } from '../api/endpoints';
import { useSession } from '../api/session';
import { CardSkeleton, EmptyState, ErrorState } from '../components/ui';
import { useAsync, useTitle } from '../hooks';
import { Link } from '../router';
import { TrackCard } from './Catalog';

export function Landing() {
  useTitle('');
  const { user } = useSession();
  const { data, error, loading, reload } = useAsync((s) => api.listTracks(undefined, s), []);
  const preview = data?.slice(0, 3);
  return (
    <>
      <section className="hero">
        <p className="eyebrow">Learn by building</p>
        <h1>Don't just say you can code. Show it.</h1>
        <p className="hero-text">
          BuildProof gives you real programming Tasks, runs your code against hidden tests, and keeps a record of
          everything you have solved.
        </p>
        <div className="hero-actions">
          {user ? <Link to="/tracks" className="btn btn-lg">Continue learning</Link> : <Link to="/signin" className="btn btn-lg">Sign in with Google</Link>}
          <Link to="/tracks" className="btn btn-secondary btn-lg">Browse Tracks</Link>
        </div>
      </section>
      <section aria-labelledby="preview-h">
        <h2 id="preview-h">Popular Tracks</h2>
        {loading && !data ? <CardSkeleton count={3} /> : error ? (
          <ErrorState error={error} onRetry={reload} />
        ) : preview && preview.length === 0 ? (
          <EmptyState title="No Tracks yet">New learning paths are on the way.</EmptyState>
        ) : (
          <div className="card-grid">{preview?.map((t) => <TrackCard key={t.id} t={t} />)}</div>
        )}
      </section>
    </>
  );
}
