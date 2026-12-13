import { api } from '../api/endpoints';
import { isAuthor, useSession } from '../api/session';
import { EmptyState, ErrorState, PageHeader, ProgressBar, Skeleton, TaskStatusBadge } from '../components/ui';
import { useAsync, useTitle } from '../hooks';
import { Link } from '../router';

export function TrackPage({ id }: { id: string }) {
  const { user } = useSession();
  const { data, error, loading, reload } = useAsync((s) => api.getTrack(id, s), [id, user?.id]);
  useTitle(data?.name ?? 'Track');

  if (loading && !data) return <Skeleton lines={5} height={24} />;
  if (error) {
    return <ErrorState error={error} onRetry={reload} title={error.status === 404 ? 'Track not found' : undefined} />;
  }
  if (!data) return null;

  const next = data.tasks.find((t) => t.status !== 'SOLVED');
  return (
    <>
      <PageHeader
        crumbs={<Link to="/tracks">Tracks</Link>}
        title={data.name}
        subtitle={data.description}
        actions={isAuthor(user) ? <Link to={`/author/tracks/${data.id}`} className="btn btn-secondary">Edit Track</Link> : undefined}
      />
      {data.solvedCount !== null && <ProgressBar value={data.solvedCount} total={data.taskCount} label="Track progress" />}
      {!user && (
        <p className="muted">
          <Link to={`/signin?next=${encodeURIComponent('/tracks/' + data.id)}`}>Sign in</Link> to open Tasks and track your progress.
        </p>
      )}
      {data.tasks.length === 0 ? (
        <EmptyState title="No Tasks in this Track yet">Authors are still adding Tasks.</EmptyState>
      ) : (
        <>
          {user && next && (
            <p><Link to={`/tasks/${next.id}`} className="btn">{data.solvedCount ? 'Continue with next Task' : 'Start the first Task'}</Link></p>
          )}
          <ol className="task-list">
            {data.tasks.map((t, i) => (
              <li key={t.id} className="task-item">
                <span className="task-num" aria-hidden="true">{i + 1}</span>
                {user ? <Link to={`/tasks/${t.id}`} className="task-title">{t.title}</Link> : <span className="task-title">{t.title}</span>}
                {t.status && <TaskStatusBadge status={t.status} />}
              </li>
            ))}
          </ol>
        </>
      )}
    </>
  );
}
