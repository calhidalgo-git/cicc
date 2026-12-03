import { Assessment } from '../domain/model/assessment.entity';
import { Attempt } from '../domain/model/attempt.entity';
import { AttemptSummary } from '../domain/model/attempt-summary.entity';
import {
  AssessmentResource,
  AttemptResource,
  AttemptSummaryResource,
} from './assessment-responses';

export class AssessmentAssembler {
  toAssessment(resource: AssessmentResource): Assessment {
    return new Assessment(resource);
  }

  toAttempt(resource: AttemptResource): Attempt {
    return new Attempt({
      ...resource,
      questions: resource.questions ?? [],
      answers: resource.answers ?? {},
      results: resource.results ?? [],
    });
  }

  toAttemptSummary(resource: AttemptSummaryResource): AttemptSummary {
    return new AttemptSummary(resource);
  }
}
