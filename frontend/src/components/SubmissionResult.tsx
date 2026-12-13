import type { Submission, TestResult } from '../api/types';
import { Alert, SubmissionBadge, SUBMISSION_LABEL, formatMemory, formatTime, isPending } from './ui';

function TestRow({ t }: { t: TestResult }) {
  const name = t.hidden ? `Hidden test ${t.position}` : `Test ${t.position}`;
  return (
    <li className={`test-row ${t.passed ? 'pass' : 'fail'}`}>
      <details open={!t.passed && !t.hidden}>
        <summary>
          <span className="test-icon" aria-hidden="true">{t.passed ? '✓' : '✗'}</span>
          <span className="test-name">{name}</span>
          <span className="test-verdict">{t.passed ? 'Passed' : SUBMISSION_LABEL[t.status]}</span>
          <span className="muted small test-meta">{formatTime(t.timeMs)} · {formatMemory(t.memoryKb)}</span>
        </summary>
        {t.hidden ? (
          <p className="muted small">Details of hidden tests are not shown.</p>
        ) : (
          <div className="test-detail">
            <div><h4>Input</h4><pre>{t.input || '(empty)'}</pre></div>
            <div><h4>Expected</h4><pre>{t.expectedOutput || '(empty)'}</pre></div>
            <div><h4>Your output</h4><pre>{t.actualOutput || '(empty)'}</pre></div>
            {t.stderr && <div className="wide"><h4>Errors</h4><pre>{t.stderr}</pre></div>}
          </div>
        )}
      </details>
    </li>
  );
}

interface Props {
  submission: Submission;
  /** Shown when grading failed for reasons outside the learner's control. */
  onRetry?: () => void;
}

/** Status banner, per-test pass/fail, time and memory (FR-13). */
export function SubmissionResult({ submission: s, onRetry }: Props) {
  const pending = isPending(s.status);
  const results = s.results ?? [];
  const notRun = s.totalCount - results.length;
  return (
    <section className="result" aria-live="polite" aria-label="Submission result">
      <div className={`result-banner banner-${s.status === 'ACCEPTED' ? 'good' : pending ? 'pending' : s.status === 'INTERNAL_ERROR' ? 'warn' : 'bad'}`}>
        <div>
          <SubmissionBadge status={s.status} />
          <h3>
            {pending
              ? s.status === 'QUEUED' ? 'Waiting for a grader…' : 'Running your code against the tests…'
              : s.status === 'ACCEPTED' ? 'All tests passed' : s.status === 'INTERNAL_ERROR' ? 'We could not grade this' : `${s.passedCount} of ${s.totalCount} tests passed`}
          </h3>
        </div>
        {!pending && (
          <dl className="result-stats">
            <div><dt>Time</dt><dd>{formatTime(s.timeMs)}</dd></div>
            <div><dt>Memory</dt><dd>{formatMemory(s.memoryKb)}</dd></div>
          </dl>
        )}
      </div>
      {s.message && !pending && (
        <Alert kind={s.status === 'INTERNAL_ERROR' ? 'warn' : 'error'} action={s.status === 'INTERNAL_ERROR' && onRetry ? <button type="button" className="btn" onClick={onRetry}>Try again</button> : undefined}>
          <pre className="inline-pre">{s.message}</pre>
        </Alert>
      )}
      {results.length > 0 && <ul className="test-list">{results.map((t) => <TestRow key={t.position} t={t} />)}</ul>}
      {!pending && notRun > 0 && s.status !== 'INTERNAL_ERROR' && <p className="muted small">{notRun} test{notRun === 1 ? '' : 's'} not run.</p>}
    </section>
  );
}
