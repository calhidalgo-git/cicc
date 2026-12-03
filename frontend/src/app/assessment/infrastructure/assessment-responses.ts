export interface AssessmentResource {
  id: number;
  title: string;
  area: string;
  minutes: number;
  passScore: number;
  maxAttempts: number;
  questionCount: number;
  attemptsUsed: number;
  attemptsLeft: number | null;
  openAttemptId: number | null;
  passed: boolean;
  canStart: boolean;
}

export interface AttemptQuestionResource {
  id: number;
  text: string;
  options: string[];
}

export interface AttemptResultResource {
  questionId: number;
  text: string;
  options: string[];
  chosen: number | null;
  correct: number;
  correctOption: string;
  explanation: string;
  right: boolean;
}

export interface AttemptResource {
  id: number;
  assessmentId: number;
  assessmentTitle: string;
  startedAt: string;
  deadline: string;
  finished: boolean;
  score: number | null;
  passed: boolean | null;
  questions: AttemptQuestionResource[];
  answers: Record<string, number>;
  results: AttemptResultResource[];
}

export interface AttemptSummaryResource {
  id: number;
  assessmentId: number;
  assessmentTitle: string;
  area: string;
  score: number;
  passed: boolean;
  startedAt: string;
}

export interface SavedAnswersResource {
  saved: boolean;
  at: string;
}
