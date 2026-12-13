import { request } from './client';
import type {
  AuthorTaskView,
  AuthResponse,
  ProgressResponse,
  Role,
  RunResult,
  StatsResponse,
  Submission,
  TaskRequest,
  TaskView,
  TrackDetail,
  TrackSummary,
  User,
} from './types';

export const api = {
  signInWithGoogle: (idToken: string) =>
    request<AuthResponse>('/auth/google', { method: 'POST', body: { idToken } }),
  devLogin: (email: string, name?: string) =>
    request<AuthResponse>('/auth/dev-login', { method: 'POST', body: { email, name } }),

  listTracks: (q?: string, signal?: AbortSignal) =>
    request<TrackSummary[]>('/tracks' + (q ? `?q=${encodeURIComponent(q)}` : ''), { publicGet: true, signal }),
  getTrack: (id: string, signal?: AbortSignal) => request<TrackDetail>(`/tracks/${id}`, { publicGet: true, signal }),
  createTrack: (b: { name: string; description: string }) =>
    request<TrackDetail>('/tracks', { method: 'POST', body: b }),
  updateTrack: (id: string, b: { name: string; description: string }) =>
    request<TrackDetail>(`/tracks/${id}`, { method: 'PUT', body: b }),
  deleteTrack: (id: string) => request<void>(`/tracks/${id}`, { method: 'DELETE' }),
  reorderTasks: (trackId: string, taskIds: string[]) =>
    request<TrackDetail>(`/tracks/${trackId}/tasks/order`, { method: 'PUT', body: { taskIds } }),

  getTask: (id: string, signal?: AbortSignal) => request<TaskView>(`/tasks/${id}`, { signal }),
  getTaskForAuthor: (id: string) => request<AuthorTaskView>(`/tasks/${id}/author`),
  createTask: (trackId: string, b: TaskRequest) =>
    request<AuthorTaskView>(`/tracks/${trackId}/tasks`, { method: 'POST', body: b }),
  updateTask: (id: string, b: TaskRequest) => request<AuthorTaskView>(`/tasks/${id}`, { method: 'PUT', body: b }),
  deleteTask: (id: string) => request<void>(`/tasks/${id}`, { method: 'DELETE' }),

  run: (taskId: string, language: string, sourceCode: string, stdin: string) =>
    request<RunResult>(`/tasks/${taskId}/run`, { method: 'POST', body: { language, sourceCode, stdin } }),
  submit: (taskId: string, language: string, sourceCode: string) =>
    request<Submission>(`/tasks/${taskId}/submissions`, { method: 'POST', body: { language, sourceCode } }),
  taskSubmissions: (taskId: string) => request<Submission[]>(`/tasks/${taskId}/submissions`),
  getSubmission: (id: string, signal?: AbortSignal) => request<Submission>(`/submissions/${id}`, { signal }),

  me: () => request<User>('/me'),
  progress: () => request<ProgressResponse>('/me/progress'),

  stats: () => request<StatsResponse>('/admin/stats'),
  users: () => request<User[]>('/admin/users'),
  setRole: (id: string, role: Role) => request<User>(`/admin/users/${id}/role`, { method: 'PATCH', body: { role } }),
};
