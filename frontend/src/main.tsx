import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { Layout } from './components/Layout';
import { RequireAuth } from './components/RequireAuth';
import { AuthorHome } from './pages/AuthorHome';
import { AuthorTaskForm } from './pages/AuthorTaskForm';
import { AuthorTrackForm } from './pages/AuthorTrackForm';
import { Catalog } from './pages/Catalog';
import { Landing } from './pages/Landing';
import { NotFound } from './pages/NotFound';
import { ProgressPage } from './pages/ProgressPage';
import { SignIn } from './pages/SignIn';
import { SubmissionPage } from './pages/SubmissionPage';
import { TaskWorkspace } from './pages/TaskWorkspace';
import { TrackPage } from './pages/TrackPage';
import { Router } from './router';
import type { Route } from './router';
import './styles.css';

// Order matters: "/author/tracks/new" must come before "/author/tracks/:id".
const routes: Route[] = [
  { path: '/', render: () => <Landing /> },
  { path: '/signin', render: () => <SignIn /> },
  { path: '/tracks', render: () => <Catalog /> },
  { path: '/tracks/:id', render: (p) => <TrackPage id={p.id} /> },
  { path: '/tasks/:id', render: (p) => <RequireAuth><TaskWorkspace id={p.id} /></RequireAuth> },
  { path: '/submissions/:id', render: (p) => <RequireAuth><SubmissionPage id={p.id} /></RequireAuth> },
  { path: '/progress', render: () => <RequireAuth><ProgressPage /></RequireAuth> },
  { path: '/author', render: () => <RequireAuth role="author"><AuthorHome /></RequireAuth> },
  { path: '/author/tracks/new', render: () => <RequireAuth role="author"><AuthorTrackForm /></RequireAuth> },
  { path: '/author/tracks/:id', render: (p) => <RequireAuth role="author"><AuthorTrackForm key={p.id} id={p.id} /></RequireAuth> },
  { path: '/author/tracks/:trackId/tasks/new', render: (p) => <RequireAuth role="author"><AuthorTaskForm trackId={p.trackId} /></RequireAuth> },
  { path: '/author/tasks/:id', render: (p) => <RequireAuth role="author"><AuthorTaskForm key={p.id} taskId={p.id} /></RequireAuth> },
];

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <Layout>
      <Router routes={routes} notFound={() => <NotFound />} />
    </Layout>
  </StrictMode>,
);
