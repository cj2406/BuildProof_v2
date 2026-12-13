import { useEffect, useState } from 'react';
import { api } from '../api/endpoints';
import type { TrackSummary } from '../api/types';
import { CardSkeleton, EmptyState, ErrorState, PageHeader, ProgressBar } from '../components/ui';
import { useAsync, useTitle } from '../hooks';
import { Link } from '../router';

export function TrackCard({ t }: { t: TrackSummary }) {
  return (
    <article className="card track-card">
      <h2 className="card-title">
        <Link to={`/tracks/${t.id}`} className="card-link">{t.name}</Link>
      </h2>
      <p className="card-text">{t.description}</p>
      <p className="muted small">{t.taskCount} {t.taskCount === 1 ? 'Task' : 'Tasks'}</p>
      {t.solvedCount !== null && <ProgressBar value={t.solvedCount} total={t.taskCount} label={`Progress in ${t.name}`} />}
    </article>
  );
}

export function Catalog() {
  useTitle('Tracks');
  const [input, setInput] = useState('');
  const [q, setQ] = useState('');
  useEffect(() => {
    const h = setTimeout(() => setQ(input.trim()), 250);
    return () => clearTimeout(h);
  }, [input]);
  const { data, error, loading, reload } = useAsync((signal) => api.listTracks(q, signal), [q]);

  return (
    <>
      <PageHeader title="Tracks" subtitle="Pick a learning path and work through its Tasks in order." />
      <div className="search">
        <label htmlFor="track-search" className="sr-only">Search Tracks</label>
        <input id="track-search" type="search" placeholder="Search Tracks…" value={input} onChange={(e) => setInput(e.target.value)} />
      </div>
      {loading && !data ? <CardSkeleton /> : error ? (
        <ErrorState error={error} onRetry={reload} />
      ) : data && data.length === 0 ? (
        <EmptyState title={q ? 'No Tracks match your search' : 'No Tracks yet'}>
          {q ? 'Try a different word.' : 'Check back soon. Authors are still preparing content.'}
        </EmptyState>
      ) : (
        <div className="card-grid" aria-live="polite">{data?.map((t) => <TrackCard key={t.id} t={t} />)}</div>
      )}
    </>
  );
}
