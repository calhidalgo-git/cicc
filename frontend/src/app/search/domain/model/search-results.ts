export interface SearchResourceMatch {
  id: number;
  title: string;
  displayTitle: string;
  area: string;
  displayKind: string;
  learningPathSlug: string | null;
}

export interface SearchLessonMatch {
  id: number;
  title: string;
  position: number;
  learningPathSlug: string;
  learningPathTitle: string;
}

export interface SearchPathMatch {
  id: number;
  slug: string;
  title: string;
}

export interface SearchTheoryMatch {
  slug: string;
  title: string;
}

export interface SearchAssessmentMatch {
  id: number;
  title: string;
  area: string;
  questionCount: number;
}

export interface SearchResults {
  query: string;
  resources: SearchResourceMatch[];
  lessons: SearchLessonMatch[];
  paths: SearchPathMatch[];
  theory: SearchTheoryMatch[];
  assessments: SearchAssessmentMatch[];
}
