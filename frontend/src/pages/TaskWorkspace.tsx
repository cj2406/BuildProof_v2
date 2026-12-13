import { Fragment, useEffect, useRef, useState } from 'react';
import type { ReactNode } from 'react';
import { ApiError } from '../api/client';
import { api } from '../api/endpoints';
import type { LanguageId, RunResult, Submission, TaskView } from '../api/types';
import { CodeEditor } from '../components/CodeEditor';
import { SubmissionResult } from '../components/SubmissionResult';
import {
  Alert, ErrorState, LANGUAGE_LABEL, Skeleton, SubmissionBadge, TaskStatusBadge, formatDate, formatMemory,
  formatTime, isPending,
} from '../components/ui';
import { useAsync, useDebouncedEffect, useTitle } from '../hooks';
import { Link } from '../router';

const POLL_MS = 1000;
const POLL_GIVE_UP_MS = 30_000;

function store(key: string, value?: string): string | null {
  try {
    if (value === undefined) return localStorage.getItem(key);
    localStorage.setItem(key, value);
  } catch {
    /* storage unavailable: drafts just won't persist */
  }
  return null;
}

/** Paragraphs and `inline code`; everything else stays plain text (no HTML injection). */
function RichText({ text }: { text: string }) {
  return (
    <>
      {text.split(/\n{2,}/).map((para, i) => (
        <p key={i} className="prose-p">
          {para.split('\n').map((line, j, arr) => (
            <Fragment key={j}>
              {line.split(/(`[^`]+`)/g).map((part, k): ReactNode =>
                part.startsWith('`') && part.endsWith('`') && part.length > 2 ? <code key={k}>{part.slice(1, -1)}</code> : part,
              )}
              {j < arr.length - 1 && <br />}
            </Fragment>
          ))}
        </p>
      ))}
    </>
  );
}

export function TaskWorkspace({ id }: { id: string }) {
  const task = useAsync((s) => api.getTask(id, s), [id]);
  useTitle(task.data?.title ?? 'Task');
  if (task.loading && !task.data) return <Skeleton lines={8} height={24} />;
  if (task.error && !task.data) {
    return <ErrorState error={task.error} onRetry={task.reload} title={task.error.status === 404 ? 'Task not found' : undefined} />;
  }
  if (!task.data) return null;
  // key remounts the workspace when navigating between Tasks so no state leaks across
  return <Workspace key={task.data.id} task={task.data} onSolved={task.reload} />;
}

function Workspace({ task, onSolved }: { task: TaskView; onSolved: () => void }) {
  const langKey = `bp.lang.${task.id}`;
  const [language, setLanguage] = useState<LanguageId>(() => {
    const saved = store(langKey) as LanguageId | null;
    return saved && task.languages.includes(saved) ? saved : task.languages[0];
  });
  const draftKey = (l: string) => `bp.draft.${task.id}.${l}`;
  const initial = (l: string) => store(draftKey(l)) ?? task.starterCode[l] ?? '';
  const [code, setCode] = useState(() => initial(language));
  const [loadedLang, setLoadedLang] = useState(language);
  const [stdin, setStdin] = useState(task.sampleTests[0]?.input ?? '');

  const [running, setRunning] = useState(false);
  const [runResult, setRunResult] = useState<RunResult | null>(null);
  const [runError, setRunError] = useState<ApiError | null>(null);

  const [submission, setSubmission] = useState<Submission | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState<ApiError | null>(null);
  const [timedOut, setTimedOut] = useState(false);
  const history = useAsync(() => api.taskSubmissions(task.id), [task.id]);
  const poller = useRef<(() => void) | null>(null);

  useEffect(() => () => poller.current?.(), []);

  // Save the draft shortly after typing stops (FR-10). Never save while a language switch is mid-way.
  useDebouncedEffect(() => {
    if (loadedLang === language) store(draftKey(language), code);
  }, [code, language, loadedLang], 300);

  const switchLanguage = (l: LanguageId) => {
    store(draftKey(language), code); // keep the current draft before switching
    store(langKey, l);
    setLanguage(l);
    setCode(initial(l));
    setLoadedLang(l);
  };

  const resetCode = () => {
    if (window.confirm('Reset to the starter code? Your current code in this language will be replaced.')) {
      setCode(task.starterCode[language] ?? '');
    }
  };

  const run = async () => {
    setRunning(true);
    setRunError(null);
    setRunResult(null);
    try {
      setRunResult(await api.run(task.id, language, code, stdin));
    } catch (e) {
      setRunError(e instanceof ApiError ? e : new ApiError(0, 'UNKNOWN', 'Run failed'));
    } finally {
      setRunning(false);
    }
  };

  const poll = (subId: string) => {
    poller.current?.();
    let cancelled = false;
    let timer: ReturnType<typeof setTimeout>;
    const started = Date.now();
    setTimedOut(false);
    const tick = async () => {
      if (cancelled) return;
      try {
        const s = await api.getSubmission(subId);
        if (cancelled) return;
        setSubmission(s);
        if (!isPending(s.status)) {
          history.reload();
          if (s.status === 'ACCEPTED') onSolved();
          return;
        }
      } catch (e) {
        if (cancelled) return;
        if (e instanceof ApiError && (e.status === 401 || e.status === 404)) return; // session/auth handled elsewhere
        // other errors are transient: keep trying until we give up below
      }
      if (Date.now() - started >= POLL_GIVE_UP_MS) {
        setTimedOut(true);
        return;
      }
      timer = setTimeout(tick, POLL_MS);
    };
    timer = setTimeout(tick, POLL_MS);
    poller.current = () => {
      cancelled = true;
      clearTimeout(timer);
    };
  };

  const submit = async () => {
    setSubmitting(true);
    setSubmitError(null);
    setRunError(null);
    setTimedOut(false);
    store(draftKey(language), code);
    try {
      const s = await api.submit(task.id, language, code);
      setSubmission(s);
      poll(s.id);
    } catch (e) {
      setSubmission(null);
      setSubmitError(e instanceof ApiError ? e : new ApiError(0, 'UNKNOWN', 'Submit failed'));
    } finally {
      setSubmitting(false);
    }
  };

  const pending = submission ? isPending(submission.status) : false;
  const busy = running || submitting || (pending && !timedOut);

  return (
    <div className="workspace">
      <section className="pane instructions" aria-labelledby="task-title">
        <nav className="crumbs" aria-label="Breadcrumb"><Link to="/tracks">Tracks</Link> / <Link to={`/tracks/${task.trackId}`}>{task.trackName}</Link></nav>
        <div className="title-row">
          <h1 id="task-title">{task.title}</h1>
          <TaskStatusBadge status={task.status} />
        </div>
        <div className="prose"><RichText text={task.instructions} /></div>
        <h2>Examples</h2>
        {task.sampleTests.map((t, i) => (
          <div key={i} className="sample">
            <div><h3>Input</h3><pre>{t.input || '(empty)'}</pre></div>
            <div><h3>Output</h3><pre>{t.expectedOutput || '(empty)'}</pre></div>
          </div>
        ))}
        {task.hiddenTestCount > 0 && (
          <p className="muted small">
            Your submission is also graded against {task.hiddenTestCount} hidden test{task.hiddenTestCount === 1 ? '' : 's'}. Think about edge cases.
          </p>
        )}
        <div className="task-nav">
          {task.previousTaskId ? <Link to={`/tasks/${task.previousTaskId}`} className="btn btn-secondary">← Previous</Link> : <span />}
          {task.nextTaskId ? <Link to={`/tasks/${task.nextTaskId}`} className="btn btn-secondary">Next →</Link> : <span />}
        </div>
      </section>

      <section className="pane work" aria-label="Code workspace">
        <div className="toolbar">
          <div className="lang-pick">
            <label htmlFor="lang">Language</label>
            <select id="lang" value={language} onChange={(e) => switchLanguage(e.target.value as LanguageId)}>
              {task.languages.map((l) => <option key={l} value={l}>{LANGUAGE_LABEL[l] ?? l}</option>)}
            </select>
          </div>
          <button type="button" className="btn btn-ghost" onClick={resetCode}>Reset code</button>
        </div>

        <CodeEditor value={code} onChange={setCode} language={language} />

        <div className="field">
          <label htmlFor="stdin">Sample input for Run</label>
          <textarea id="stdin" rows={3} value={stdin} onChange={(e) => setStdin(e.target.value)} className="mono" />
        </div>

        <div className="actions">
          <button type="button" className="btn btn-secondary" onClick={run} disabled={busy}>{running ? 'Running…' : 'Run'}</button>
          <button type="button" className="btn" onClick={submit} disabled={busy}>{submitting ? 'Submitting…' : 'Submit'}</button>
        </div>

        <div className="output" aria-live="polite">
          {runError && (
            <Alert kind={runError.code === 'GRADER_UNAVAILABLE' ? 'warn' : 'error'} action={<button type="button" className="btn" onClick={run} disabled={busy}>Try again</button>}>
              {runError.message}
              {runError.code === 'GRADER_UNAVAILABLE' && ' Your code is kept.'}
            </Alert>
          )}
          {runResult && <RunOutput r={runResult} />}
          {submitError && (
            <Alert kind={submitError.code === 'GRADER_UNAVAILABLE' ? 'warn' : 'error'} action={<button type="button" className="btn" onClick={submit} disabled={busy}>Try again</button>}>
              {submitError.message}
            </Alert>
          )}
          {timedOut && (
            <Alert kind="warn" action={<span className="btn-row">
              <button type="button" className="btn" onClick={() => submission && poll(submission.id)}>Keep waiting</button>
              <button type="button" className="btn btn-secondary" onClick={submit}>Submit again</button>
            </span>}>
              Grading is taking longer than usual.
            </Alert>
          )}
          {submission && <SubmissionResult submission={submission} onRetry={submit} />}
        </div>

        <details className="history">
          <summary>Your submissions for this Task{history.data ? ` (${history.data.length})` : ''}</summary>
          {history.loading && !history.data ? <Skeleton lines={2} /> : history.error ? (
            <ErrorState error={history.error} onRetry={history.reload} />
          ) : history.data && history.data.length === 0 ? (
            <p className="muted">No submissions yet.</p>
          ) : (
            <ul className="plain-list">
              {history.data?.map((s) => (
                <li key={s.id} className="history-row">
                  <SubmissionBadge status={s.status} />
                  <span>{LANGUAGE_LABEL[s.language] ?? s.language}</span>
                  <span className="muted small">{s.passedCount}/{s.totalCount} · {formatTime(s.timeMs)} · {formatMemory(s.memoryKb)}</span>
                  <Link to={`/submissions/${s.id}`}>{formatDate(s.createdAt)}</Link>
                </li>
              ))}
            </ul>
          )}
        </details>
      </section>
    </div>
  );
}

function RunOutput({ r }: { r: RunResult }) {
  const ok = r.status === 'ACCEPTED';
  return (
    <section className="run-output" aria-label="Run output">
      <div className="run-head">
        <SubmissionBadge status={r.status} label={ok ? 'Ran successfully' : undefined} />
        <span className="muted small">{formatTime(r.timeMs)} · {formatMemory(r.memoryKb)}</span>
      </div>
      {r.compileOutput && <><h4>Compiler output</h4><pre className="err">{r.compileOutput}</pre></>}
      <h4>Output</h4>
      <pre>{r.stdout || '(no output)'}</pre>
      {r.stderr && <><h4>Errors</h4><pre className="err">{r.stderr}</pre></>}
      {r.message && !r.compileOutput && !r.stderr && <pre className="err">{r.message}</pre>}
    </section>
  );
}
