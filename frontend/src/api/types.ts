export type Role = 'LEARNER' | 'AUTHOR' | 'ADMIN';
export type LanguageId = 'java' | 'javascript' | 'python';
export type TaskStatus = 'NOT_STARTED' | 'ATTEMPTED' | 'SOLVED';
export type SubmissionStatus =
  | 'QUEUED'
  | 'PROCESSING'
  | 'ACCEPTED'
  | 'WRONG_ANSWER'
  | 'TIME_LIMIT_EXCEEDED'
  | 'COMPILATION_ERROR'
  | 'RUNTIME_ERROR'
  | 'INTERNAL_ERROR';

export interface User {
  id: string;
  email: string;
  name: string;
  pictureUrl: string | null;
  role: Role;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresIn: number;
  user: User;
}

export interface TrackSummary {
  id: string;
  name: string;
  description: string;
  taskCount: number;
  solvedCount: number | null;
}

export interface TaskSummary {
  id: string;
  title: string;
  position: number;
  status: TaskStatus | null;
}

export interface TrackDetail {
  id: string;
  name: string;
  description: string;
  taskCount: number;
  solvedCount: number | null;
  tasks: TaskSummary[];
}

export interface SampleTest {
  input: string;
  expectedOutput: string;
}

export interface TaskView {
  id: string;
  trackId: string;
  trackName: string;
  title: string;
  instructions: string;
  position: number;
  languages: LanguageId[];
  starterCode: Record<string, string>;
  sampleTests: SampleTest[];
  hiddenTestCount: number;
  status: TaskStatus;
  previousTaskId: string | null;
  nextTaskId: string | null;
}

export interface AuthorTestCase {
  input: string;
  expectedOutput: string;
  hidden: boolean;
}

export interface AuthorTaskView {
  id: string;
  trackId: string;
  trackName: string;
  title: string;
  instructions: string;
  position: number;
  starterCode: Record<string, string>;
  testCases: AuthorTestCase[];
}

export interface TaskRequest {
  title: string;
  instructions: string;
  starterCode: Record<string, string>;
  testCases: AuthorTestCase[];
}

export interface RunResult {
  status: SubmissionStatus;
  stdout: string;
  stderr: string;
  compileOutput: string;
  message: string;
  timeMs: number | null;
  memoryKb: number | null;
}

export interface TestResult {
  position: number;
  hidden: boolean;
  status: SubmissionStatus;
  passed: boolean;
  input?: string;
  expectedOutput?: string;
  actualOutput?: string;
  stderr?: string;
  timeMs?: number;
  memoryKb?: number;
}

export interface Submission {
  id: string;
  taskId: string;
  taskTitle: string;
  trackId: string;
  trackName: string;
  language: LanguageId;
  status: SubmissionStatus;
  message?: string;
  passedCount: number;
  totalCount: number;
  timeMs?: number;
  memoryKb?: number;
  createdAt: string;
  sourceCode?: string;
  results?: TestResult[];
}

export interface TrackProgress {
  trackId: string;
  trackName: string;
  totalTasks: number;
  solvedTasks: number;
}

export interface ProgressResponse {
  tracks: TrackProgress[];
  recentSubmissions: Submission[];
}

export interface TaskStat {
  taskId: string;
  taskTitle: string;
  trackId: string;
  trackName: string;
  submissions: number;
  accepted: number;
  learnersAttempted: number;
  learnersSolved: number;
}

export interface StatsResponse {
  totalSubmissions: number;
  totalAccepted: number;
  tasks: TaskStat[];
}

export interface FieldIssue {
  field: string;
  message: string;
}
