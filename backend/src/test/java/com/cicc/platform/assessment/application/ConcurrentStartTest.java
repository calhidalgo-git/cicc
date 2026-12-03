package com.cicc.platform.assessment.application;

import com.cicc.platform.assessment.application.commandservices.AssessmentCommandService;
import com.cicc.platform.assessment.application.commandservices.AttemptCommandService;
import com.cicc.platform.assessment.domain.model.commands.CreateAssessmentCommand;
import com.cicc.platform.assessment.domain.model.commands.CreateQuestionCommand;
import com.cicc.platform.assessment.domain.model.commands.StartAttemptCommand;
import com.cicc.platform.assessment.domain.model.aggregates.Assessment;
import com.cicc.platform.shared.application.result.Result;
import com.cicc.platform.iam.interfaces.acl.IamContextFacade;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Two starts at the same time leave a single open attempt (D9), thanks to the unique constraint.
 */
@SpringBootTest
@ActiveProfiles("test")
class ConcurrentStartTest {
    @Autowired
    private AssessmentCommandService assessmentCommandService;

    @Autowired
    private AttemptCommandService attemptCommandService;

    @Autowired
    private IamContextFacade iamContextFacade;

    @Test
    void simultaneousStartsReturnTheSameOpenAttempt() throws Exception {
        var created = assessmentCommandService.handle(new CreateAssessmentCommand("Concurrencia", "Mainframe", 20, 70, 0));
        var assessmentId = ((Result.Success<Assessment, ?>) (Result<Assessment, ?>) created).value().getId();
        assessmentCommandService.handle(new CreateQuestionCommand(assessmentId, "¿Una?", List.of("a", "b"), 0, "x"));
        var userId = iamContextFacade.createUser("concurrente", "Calidad2026!", "Concurrente", List.of());

        var threads = 8;
        var ready = new CountDownLatch(threads);
        var go = new CountDownLatch(1);
        Callable<Long> start = () -> {
            ready.countDown();
            go.await();
            var result = attemptCommandService.handle(new StartAttemptCommand(userId, assessmentId, Instant.now()));
            return ((Result.Success<AttemptCommandService.StartedAttempt, ?>) (Result<AttemptCommandService.StartedAttempt, ?>) result)
                    .value().attempt().getId();
        };
        try (var pool = Executors.newFixedThreadPool(threads)) {
            var futures = new java.util.ArrayList<java.util.concurrent.Future<Long>>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(start));
            }
            ready.await();
            go.countDown();
            var ids = new HashSet<Long>();
            for (var future : futures) {
                ids.add(future.get());
            }
            assertThat(ids).hasSize(1);
        }
    }
}
