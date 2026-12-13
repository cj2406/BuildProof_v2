import type { ReactNode } from 'react';
import { ApiError } from '../api/client';
import type { SubmissionStatus, TaskStatus } from '../api/types';

export const SUBMISSION_LABEL: Record<SubmissionStatus, string> = {
  QUEUED: 'In Queue',
  PROCESSING: 'Processing',
  ACCEPTED: 'Accepted',
  WRONG_ANSWER: 'Wrong Answer',
  TIME_LIMIT_EXCEEDED: 'Time Limit Exceeded',
  COMPILATION_ERROR: 'Compilation Error',
  RUNTIME_ERROR: 'Runtime Error',
  INTERNAL_ERROR: 'Internal Error',
};

export const TASK_STATUS_LABEL: Record<TaskStatus, string> = {
  NOT_STARTED: 'Not started',
  ATTEMPTED: 'Attempted',
  SOLVED: 'Solved',
};

export const LANGUAGE_LABEL: Record<string, string> = {
  java: 'Java',
  javascript: 'JavaScript',
  python: 'Python',
};

export function isPending(s: SubmissionStatus): boolean {
  return s === 'QUEUED' || s === 'PROCESSING';
}

export function Spinner({ label = 'Loading' }: { label?: string }) {
  return (
    <span className="spinner" role="status">
      <span className="spinner-dot" aria-hidden="true" />
      <span className="sr-only">{label}</span>
    </span>
  );
}

export function Skeleton({ lines = 3, height = 18 }: { lines?: number; height?: number }) {
  return (
    <div className="skeleton-group" aria-busy="true" aria-label="Loading">
      {Array.from({ length: lines }, (_, i) => (
        <div key={i} className="skeleton" style={{ height, width: `${100 - (i % 3) * 12}%` }} />
      ))}
    </div>
  );
}

export function CardSkeleton({ count = 3 }: { count?: number }) {
  return (
    <div className="card-grid" aria-busy="true" aria-label="Loading">
      {Array.from({ length: count }, (_, i) => (
        <div key={i} className="card">
          <div className="skeleton" style={{ height: 22, width: '60%' }} />
          <div className="skeleton" style={{ height: 14, marginTop: 14 }} />
          <div className="skeleton" style={{ height: 14, width: '80%', marginTop: 8 }} />
          <div className="skeleton" style={{ height: 8, marginTop: 22 }} />
        </div>
      ))}
    </div>
  );
}

export function ErrorState({ error, onRetry, title }: { error: ApiError | Error; onRetry?: () => void; title?: string }) {
  const net = error instanceof ApiError && error.status === 0;
  return (
    <div className="state state-error" role="alert">
      <h2>{title ?? (net ? "Can't reach the server" : 'Something went wrong')}</h2>
      <p>{error.message}</p>
      {onRetry && (
        <button type="button" className="btn" onClick={onRetry}>
          Try again
        </button>
      )}
    </div>
  );
}

export function EmptyState({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="state">
      <h2>{title}</h2>
      {children && <p>{children}</p>}
    </div>
  );
}

export function Alert({ kind = 'info', children, action }: { kind?: 'info' | 'error' | 'warn' | 'success'; children: ReactNode; action?: ReactNode }) {
  return (
    <div className={`alert alert-${kind}`} role={kind === 'error' ? 'alert' : 'status'}>
      <div>{children}</div>
      {action}
    </div>
  );
}

export function SubmissionBadge({ status, label }: { status: SubmissionStatus; label?: string }) {
  const tone =
    status === 'ACCEPTED' ? 'good' : isPending(status) ? 'pending' : status === 'INTERNAL_ERROR' ? 'warn' : 'bad';
  return <span className={`badge badge-${tone}`}>{label ?? SUBMISSION_LABEL[status]}</span>;
}

export function TaskStatusBadge({ status }: { status: TaskStatus }) {
  const tone = status === 'SOLVED' ? 'good' : status === 'ATTEMPTED' ? 'warn' : 'muted';
  return <span className={`badge badge-${tone}`}>{TASK_STATUS_LABEL[status]}</span>;
}

export function ProgressBar({ value, total, label }: { value: number; total: number; label: string }) {
  const pct = total === 0 ? 0 : Math.round((value / total) * 100);
  return (
    <div className="progress">
      <div
        className="progress-track"
        role="progressbar"
        aria-label={label}
        aria-valuemin={0}
        aria-valuemax={total}
        aria-valuenow={value}
        aria-valuetext={`${value} of ${total} solved`}
      >
        <div className="progress-fill" style={{ width: `${pct}%` }} />
      </div>
      <span className="progress-text">
        {value}/{total} solved
      </span>
    </div>
  );
}

export function PageHeader({ title, subtitle, actions, crumbs }: { title: string; subtitle?: ReactNode; actions?: ReactNode; crumbs?: ReactNode }) {
  return (
    <header className="page-header">
      {crumbs && <nav className="crumbs" aria-label="Breadcrumb">{crumbs}</nav>}
      <div className="page-header-row">
        <div>
          <h1>{title}</h1>
          {subtitle && <p className="muted">{subtitle}</p>}
        </div>
        {actions && <div className="page-actions">{actions}</div>}
      </div>
    </header>
  );
}

export function formatDate(iso: string): string {
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return iso;
  return d.toLocaleString(undefined, { dateStyle: 'medium', timeStyle: 'short' });
}

export function formatMemory(kb?: number | null): string {
  if (kb == null) return '–';
  return kb >= 1024 ? `${(kb / 1024).toFixed(1)} MB` : `${kb} KB`;
}

export function formatTime(ms?: number | null): string {
  return ms == null ? '–' : `${ms} ms`;
}
