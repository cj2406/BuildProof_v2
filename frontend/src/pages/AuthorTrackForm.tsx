import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { ApiError } from '../api/client';
import { api } from '../api/endpoints';
import { Alert, EmptyState, ErrorState, PageHeader, Skeleton } from '../components/ui';
import { Field, errAttrs } from '../components/forms';
import { useAsync, useTitle } from '../hooks';
import { Link, navigate } from '../router';

export function AuthorTrackForm({ id }: { id?: string }) {
  useTitle(id ? 'Edit Track' : 'New Track');
  const track = useAsync(async (s) => (id ? api.getTrack(id, s) : null), [id]);
  const [name, setName] = useState('');
  const [description, setDescription] = useState('');
  const [err, setErr] = useState<ApiError | null>(null);
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);
  const [moveError, setMoveError] = useState<string | null>(null);

  useEffect(() => {
    if (track.data) {
      setName(track.data.name);
      setDescription(track.data.description);
    }
  }, [track.data?.id]); // eslint-disable-line react-hooks/exhaustive-deps

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setErr(null);
    setSaved(false);
    try {
      if (id) {
        await api.updateTrack(id, { name, description });
        setSaved(true);
        track.reload();
      } else {
        const t = await api.createTrack({ name, description });
        navigate(`/author/tracks/${t.id}`, { replace: true });
      }
    } catch (e2) {
      setErr(e2 instanceof ApiError ? e2 : new ApiError(0, 'UNKNOWN', 'Could not save'));
    } finally {
      setSaving(false);
    }
  };

  const removeTrack = async () => {
    if (!id || !window.confirm('Delete this Track, all its Tasks and every learner submission for them? This cannot be undone.')) return;
    try {
      await api.deleteTrack(id);
      navigate('/author', { replace: true });
    } catch (e) {
      setErr(e instanceof ApiError ? e : null);
    }
  };

  const move = async (index: number, delta: number) => {
    if (!track.data) return;
    const ids = track.data.tasks.map((t) => t.id);
    const j = index + delta;
    if (j < 0 || j >= ids.length) return;
    [ids[index], ids[j]] = [ids[j], ids[index]];
    setMoveError(null);
    try {
      track.setData(await api.reorderTasks(track.data.id, ids));
    } catch (e) {
      setMoveError(e instanceof ApiError ? e.message : 'Could not reorder');
    }
  };

  const removeTask = async (taskId: string, title: string) => {
    if (!window.confirm(`Delete the Task "${title}" and all submissions for it?`)) return;
    try {
      await api.deleteTask(taskId);
      track.reload();
    } catch (e) {
      setMoveError(e instanceof ApiError ? e.message : 'Could not delete');
    }
  };

  if (id && track.loading && !track.data) return <Skeleton lines={4} height={24} />;
  if (id && track.error && !track.data) return <ErrorState error={track.error} onRetry={track.reload} title={track.error.status === 404 ? 'Track not found' : undefined} />;

  const nameErr = err?.fieldMessage('name');
  const descErr = err?.fieldMessage('description');
  return (
    <>
      <PageHeader crumbs={<Link to="/author">Author</Link>} title={id ? 'Edit Track' : 'New Track'} />
      <form onSubmit={submit} noValidate className="form">
        <Field id="t-name" label="Name" error={nameErr} hint={`${name.length}/100`}>
          <input id="t-name" value={name} maxLength={100} onChange={(e) => setName(e.target.value)} required {...errAttrs('t-name', nameErr)} />
        </Field>
        <Field id="t-desc" label="Description" error={descErr} hint={`${description.length}/1000`}>
          <textarea id="t-desc" rows={4} value={description} maxLength={1000} onChange={(e) => setDescription(e.target.value)} required {...errAttrs('t-desc', descErr)} />
        </Field>
        {err && !nameErr && !descErr && <Alert kind="error">{err.message}</Alert>}
        {saved && <Alert kind="success">Saved.</Alert>}
        <div className="actions">
          <button className="btn" type="submit" disabled={saving}>{saving ? 'Saving…' : id ? 'Save changes' : 'Create Track'}</button>
          {id && <button type="button" className="btn btn-danger" onClick={removeTrack}>Delete Track</button>}
        </div>
      </form>

      {id && track.data && (
        <>
          <h2>Tasks</h2>
          {moveError && <Alert kind="error">{moveError}</Alert>}
          {track.data.tasks.length === 0 ? <EmptyState title="No Tasks yet">Add the first Task to this Track.</EmptyState> : (
            <ol className="plain-list">
              {track.data.tasks.map((t, i) => (
                <li key={t.id} className="admin-row">
                  <span>{i + 1}. {t.title}</span>
                  <span className="btn-row">
                    <button type="button" className="btn btn-ghost" onClick={() => move(i, -1)} disabled={i === 0} aria-label={`Move ${t.title} up`}>↑</button>
                    <button type="button" className="btn btn-ghost" onClick={() => move(i, 1)} disabled={i === track.data!.tasks.length - 1} aria-label={`Move ${t.title} down`}>↓</button>
                    <Link to={`/author/tasks/${t.id}`} className="btn btn-secondary">Edit</Link>
                    <button type="button" className="btn btn-danger" onClick={() => removeTask(t.id, t.title)}>Delete</button>
                  </span>
                </li>
              ))}
            </ol>
          )}
          <p><Link to={`/author/tracks/${id}/tasks/new`} className="btn">Add Task</Link></p>
        </>
      )}
    </>
  );
}
