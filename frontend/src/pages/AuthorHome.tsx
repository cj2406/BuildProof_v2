import { useState } from 'react';
import { ApiError } from '../api/client';
import { api } from '../api/endpoints';
import { useSession } from '../api/session';
import type { Role } from '../api/types';
import { Alert, EmptyState, ErrorState, PageHeader, Skeleton } from '../components/ui';
import { useAsync, useTitle } from '../hooks';
import { Link } from '../router';

export function AuthorHome() {
  useTitle('Author');
  const { user } = useSession();
  const tracks = useAsync((s) => api.listTracks(undefined, s), []);
  const stats = useAsync(() => api.stats(), []);
  return (
    <>
      <PageHeader title="Author" subtitle="Create Tracks and Tasks, and see how learners are doing." actions={<Link to="/author/tracks/new" className="btn">New Track</Link>} />
      <h2>Tracks</h2>
      {tracks.loading && !tracks.data ? <Skeleton lines={3} /> : tracks.error ? <ErrorState error={tracks.error} onRetry={tracks.reload} /> :
        tracks.data && tracks.data.length === 0 ? <EmptyState title="No Tracks yet">Create the first one.</EmptyState> : (
          <ul className="plain-list">
            {tracks.data?.map((t) => (
              <li key={t.id} className="admin-row">
                <span><strong>{t.name}</strong> <span className="muted small">· {t.taskCount} Tasks</span></span>
                <Link to={`/author/tracks/${t.id}`} className="btn btn-secondary">Edit</Link>
              </li>
            ))}
          </ul>
        )}

      <h2>Submission stats</h2>
      {stats.loading && !stats.data ? <Skeleton lines={3} /> : stats.error ? <ErrorState error={stats.error} onRetry={stats.reload} /> :
        stats.data && stats.data.tasks.length === 0 ? <EmptyState title="No Tasks yet" /> : (
          <>
            <p className="muted">{stats.data?.totalSubmissions} graded submissions, {stats.data?.totalAccepted} accepted.</p>
            <div className="table-wrap">
              <table>
                <thead><tr><th>Task</th><th>Submissions</th><th>Accepted</th><th>Learners tried</th><th>Learners solved</th></tr></thead>
                <tbody>
                  {stats.data?.tasks.map((t) => (
                    <tr key={t.taskId}>
                      <td>{t.taskTitle}<div className="muted small">{t.trackName}</div></td>
                      <td>{t.submissions}</td><td>{t.accepted}</td><td>{t.learnersAttempted}</td><td>{t.learnersSolved}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        )}
      {user?.role === 'ADMIN' && <UsersAdmin meId={user.id} />}
    </>
  );
}

function UsersAdmin({ meId }: { meId: string }) {
  const users = useAsync(() => api.users(), []);
  const [msg, setMsg] = useState<{ kind: 'success' | 'error'; text: string } | null>(null);
  const change = async (id: string, role: Role) => {
    setMsg(null);
    try {
      await api.setRole(id, role);
      setMsg({ kind: 'success', text: 'Role updated.' });
      users.reload();
    } catch (e) {
      setMsg({ kind: 'error', text: e instanceof ApiError ? e.message : 'Could not update role' });
    }
  };
  return (
    <>
      <h2>Users and roles</h2>
      <p className="muted">Everyone starts as a Learner. Give someone Author to let them edit content.</p>
      {msg && <Alert kind={msg.kind}>{msg.text}</Alert>}
      {users.loading && !users.data ? <Skeleton lines={3} /> : users.error ? <ErrorState error={users.error} onRetry={users.reload} /> : (
        <div className="table-wrap">
          <table>
            <thead><tr><th>Name</th><th>Email</th><th>Role</th></tr></thead>
            <tbody>
              {users.data?.map((u) => (
                <tr key={u.id}>
                  <td>{u.name}</td><td>{u.email}</td>
                  <td>
                    <label className="sr-only" htmlFor={`role-${u.id}`}>Role for {u.name}</label>
                    <select id={`role-${u.id}`} value={u.role} disabled={u.id === meId} onChange={(e) => change(u.id, e.target.value as Role)}>
                      <option value="LEARNER">Learner</option><option value="AUTHOR">Author</option><option value="ADMIN">Admin</option>
                    </select>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
