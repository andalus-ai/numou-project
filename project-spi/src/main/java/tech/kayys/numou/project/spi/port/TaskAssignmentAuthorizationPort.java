package tech.kayys.numou.project.spi.port;

import tech.kayys.numou.project.spi.assignment.TaskAssignmentAuthorizationRequest;
import java.util.concurrent.CompletionStage;

/** Authoritative actor-to-Project/task authorization, independent of resource eligibility. */
@FunctionalInterface
public interface TaskAssignmentAuthorizationPort {
    /** Returns false when the actor may not assign resources to this task. */
    CompletionStage<Boolean> authorize(TaskAssignmentAuthorizationRequest request);
}
