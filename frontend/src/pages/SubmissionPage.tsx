import { useEffect } from 'react';
import { api } from '../api/endpoints';
import { SubmissionResult } from '../components/SubmissionResult';
import { ErrorState, LANGUAGE_LABEL, PageHeader, Skeleton, formatDate, isPending } from '../components/ui';
import { useAsync, useTitle } from '../hooks';
import { Link } from '../router';

export function SubmissionPage({ id }: { id: string }) {
  const { data, error, loading, reload } = useAsync((s) => api.getSubmission(id, s), [id]);
  useTitle('Submission');

  // keep polling while grading is still going
  useEffect(() => {
    if (data && isPending(data.status)) {
      const t = setTimeout(reload, 1000);
      return () => clearTimeout(t);
    }
  }, [data, reload]);

  if (loading && !data) return <Skeleton lines={5} height={24} />;
  if (error && !data) return <ErrorState error={error} onRetry={reload} title={error.status === 404 ? 'Submission not found' : undefined} />;
  if (!data) return null;
  return (
    <>
      <PageHeader
        crumbs={<><Link to={`/tracks/${data.trackId}`}>{data.trackName}</Link> / <Link to={`/tasks/${data.taskId}`}>{data.taskTitle}</Link></>}
        title="Submission"
        subtitle={`${LANGUAGE_LABEL[data.language] ?? data.language} · ${formatDate(data.createdAt)}`}
        actions={<Link to={`/tasks/${data.taskId}`} className="btn">Back to Task</Link>}
      />
      <SubmissionResult submission={data} />
      {data.sourceCode && (<><h2>Your code</h2><pre className="code-view">{data.sourceCode}</pre></>)}
    </>
  );
}
