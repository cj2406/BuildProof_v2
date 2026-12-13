import { useEffect, useState } from 'react';
import type { FormEvent } from 'react';
import { ApiError } from '../api/client';
import { api } from '../api/endpoints';
import type { AuthorTestCase } from '../api/types';
import { Alert, ErrorState, LANGUAGE_LABEL, PageHeader, Skeleton } from '../components/ui';
import { Field, errAttrs } from '../components/forms';
import { useAsync, useTitle } from '../hooks';
import { Link, navigate } from '../router';

const LANGS = ['java', 'javascript', 'python'] as const;
const emptyCase = (): AuthorTestCase => ({ input: '', expectedOutput: '', hidden: false });

/** Create (trackId given) or edit (taskId given) a Task. */
export function AuthorTaskForm({ trackId, taskId }: { trackId?: string; taskId?: string }) {
  useTitle(taskId ? 'Edit Task' : 'New Task');
  const existing = useAsync(async () => (taskId ? api.getTaskForAuthor(taskId) : null), [taskId]);
  const [title, setTitle] = useState('');
  const [instructions, setInstructions] = useState('');
  const [starter, setStarter] = useState<Record<string, string>>({});
  const [cases, setCases] = useState<AuthorTestCase[]>([emptyCase()]);
  const [err, setErr] = useState<ApiError | null>(null);
  const [saving, setSaving] = useState(false);
  const [saved, setSaved] = useState(false);

  useEffect(() => {
    const t = existing.data;
    if (t) {
      setTitle(t.title);
      setInstructions(t.instructions);
      setStarter(t.starterCode);
      setCases(t.testCases.length ? t.testCases : [emptyCase()]);
    }
  }, [existing.data?.id]); // eslint-disable-line react-hooks/exhaustive-deps

  const parentTrack = existing.data?.trackId ?? trackId;

  const submit = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setErr(null);
    setSaved(false);
    const body = { title, instructions, starterCode: starter, testCases: cases };
    try {
      if (taskId) {
        await api.updateTask(taskId, body);
        setSaved(true);
      } else if (trackId) {
        await api.createTask(trackId, body);
        navigate(`/author/tracks/${trackId}`, { replace: true });
      }
    } catch (e2) {
      setErr(e2 instanceof ApiError ? e2 : new ApiError(0, 'UNKNOWN', 'Could not save'));
    } finally {
      setSaving(false);
    }
  };

  const setCase = (i: number, patch: Partial<AuthorTestCase>) =>
    setCases((cs) => cs.map((c, j) => (j === i ? { ...c, ...patch } : c)));

  if (taskId && existing.loading && !existing.data) return <Skeleton lines={6} height={24} />;
  if (taskId && existing.error && !existing.data) return <ErrorState error={existing.error} onRetry={existing.reload} />;

  const titleErr = err?.fieldMessage('title');
  const instrErr = err?.fieldMessage('instructions');
  const casesErr = err?.fieldMessage('testCases');
  const knownFields = !!(titleErr || instrErr || casesErr || err?.fieldErrors.length);
  return (
    <>
      <PageHeader
        crumbs={<><Link to="/author">Author</Link> / {parentTrack ? <Link to={`/author/tracks/${parentTrack}`}>Track</Link> : 'Track'}</>}
        title={taskId ? 'Edit Task' : 'New Task'}
      />
      <form onSubmit={submit} noValidate className="form">
        <Field id="k-title" label="Title" error={titleErr}>
          <input id="k-title" value={title} maxLength={150} onChange={(e) => setTitle(e.target.value)} required {...errAttrs('k-title', titleErr)} />
        </Field>
        <Field id="k-instr" label="Instructions" error={instrErr} hint="Blank line starts a new paragraph. Wrap code in `backticks`.">
          <textarea id="k-instr" rows={8} value={instructions} onChange={(e) => setInstructions(e.target.value)} required {...errAttrs('k-instr', instrErr)} />
        </Field>

        <fieldset>
          <legend>Starter code</legend>
          <p className="hint">Learners may pick any of these languages. Leave one empty to use a default template. Java must use <code>public class Main</code>.</p>
          {LANGS.map((l) => (
            <Field key={l} id={`k-starter-${l}`} label={LANGUAGE_LABEL[l]} error={err?.fieldMessage(`starterCode[${l}]`)}>
              <textarea id={`k-starter-${l}`} className="mono" rows={6} wrap="off" value={starter[l] ?? ''} onChange={(e) => setStarter({ ...starter, [l]: e.target.value })} />
            </Field>
          ))}
        </fieldset>

        <fieldset>
          <legend>Test cases</legend>
          <p className="hint">Visible cases are shown to learners as examples. Hidden cases are only used for grading. Add at least one visible case.</p>
          {casesErr && <p className="field-error" role="alert">{casesErr}</p>}
          {cases.map((c, i) => {
            const inErr = err?.fieldMessage(`testCases[${i}].input`);
            const outErr = err?.fieldMessage(`testCases[${i}].expectedOutput`);
            return (
              <div key={i} className="case-row">
                <div className="case-head">
                  <strong>Case {i + 1}</strong>
                  <label className="check"><input type="checkbox" checked={c.hidden} onChange={(e) => setCase(i, { hidden: e.target.checked })} /> Hidden</label>
                  <button type="button" className="btn btn-ghost" onClick={() => setCases(cases.filter((_, j) => j !== i))} disabled={cases.length === 1} aria-label={`Remove case ${i + 1}`}>Remove</button>
                </div>
                <div className="case-cols">
                  <Field id={`c-in-${i}`} label="Input (stdin)" error={inErr}>
                    <textarea id={`c-in-${i}`} className="mono" rows={3} value={c.input} onChange={(e) => setCase(i, { input: e.target.value })} {...errAttrs(`c-in-${i}`, inErr)} />
                  </Field>
                  <Field id={`c-out-${i}`} label="Expected output" error={outErr}>
                    <textarea id={`c-out-${i}`} className="mono" rows={3} value={c.expectedOutput} onChange={(e) => setCase(i, { expectedOutput: e.target.value })} {...errAttrs(`c-out-${i}`, outErr)} />
                  </Field>
                </div>
              </div>
            );
          })}
          <button type="button" className="btn btn-secondary" onClick={() => setCases([...cases, emptyCase()])} disabled={cases.length >= 30}>Add test case</button>
        </fieldset>

        {err && !knownFields && <Alert kind="error">{err.message}</Alert>}
        {err && knownFields && <Alert kind="error">Please fix the highlighted fields.</Alert>}
        {saved && <Alert kind="success">Saved.</Alert>}
        <div className="actions">
          <button className="btn" type="submit" disabled={saving}>{saving ? 'Saving…' : taskId ? 'Save changes' : 'Create Task'}</button>
          {parentTrack && <Link to={`/author/tracks/${parentTrack}`} className="btn btn-secondary">Back to Track</Link>}
        </div>
      </form>
    </>
  );
}
