import { api } from '../api/endpoints';
import { EmptyState, ErrorState, PageHeader, ProgressBar, Skeleton, SubmissionBadge, formatDate, LANGUAGE_LABEL } from '../components/ui';
import { useAsync, useTitle } from '../hooks';
import { Link } from '../router';

export function ProgressPage() {
  useTitle('My progress');
  const { data, error, loading, reload } = useAsync(() => api.progress(), []);
  if (loading && !data) return <Skeleton lines={6} height={26} />;
  if (error) return <ErrorState error={error} onRetry={reload} />;
  if (!data) return null;
  return (
    <>
      <PageHeader title="My progress" subtitle="Your record of solved Tasks." />
      <h2>Tracks</h2>
      {data.tracks.length === 0 ? (
        <EmptyState title="No Tracks yet">Once Tracks exist you will see your progress here.</EmptyState>
      ) : (
        <ul className="plain-list">
          {data.tracks.map((t) => (
            <li key={t.trackId} className="progress-row">
              <Link to={`/tracks/${t.trackId}`}>{t.trackName}</Link>
              <ProgressBar value={t.solvedTasks} total={t.totalTasks} label={`Progress in ${t.trackName}`} />
            </li>
          ))}
        </ul>
      )}
      <h2>Recent submissions</h2>
      {data.recentSubmissions.length === 0 ? (
        <EmptyState title="No submissions yet">Open a Task, write some code and press Submit.</EmptyState>
      ) : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Task</th><th>Language</th><th>Result</th><th>Tests</th><th>When</th></tr></thead>
            <tbody>
              {data.recentSubmissions.map((s) => (
                <tr key={s.id}>
                  <td><Link to={`/submissions/${s.id}`}>{s.taskTitle}</Link><div className="muted small">{s.trackName}</div></td>
                  <td>{LANGUAGE_LABEL[s.language] ?? s.language}</td>
                  <td><SubmissionBadge status={s.status} /></td>
                  <td>{s.passedCount}/{s.totalCount}</td>
                  <td>{formatDate(s.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
