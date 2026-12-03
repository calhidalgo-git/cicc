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

/** GET /api/v1/questions and GET /api/v1/assessments/{id}/questions */
export interface QuestionResource {
  id: number;
  assessmentId: number;
  assessmentTitle: string;
  text: string;
  options: string[];
  correct: number;
  explanation: string;
}

/** Body of POST /api/v1/assessments/{id}/questions and PUT /api/v1/questions/{id} */
export interface QuestionRequestResource {
  text: string;
  options: string[];
  correct: number;
  explanation: string;
}

/** Body of POST /api/v1/assessments and PUT /api/v1/assessments/{id}. maxAttempts 0 means no limit. */
export interface AssessmentRequestResource {
  title: string;
  area: string;
  minutes: number;
  passScore: number;
  maxAttempts: number;
}

/** POST /api/v1/question-imports */
export interface QuestionImportResource {
  imported: number;
}
