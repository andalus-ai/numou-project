package tech.kayys.numou.project.spi.port;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import tech.kayys.numou.project.domain.task.TaskAssignment;
import tech.kayys.numou.project.domain.task.TaskAssignmentId;
import tech.kayys.numou.project.spi.assignment.TaskAssignmentIdempotencyLookup;
import tech.kayys.numou.project.spi.assignment.TaskAssignmentIntent;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

/**
 * Tenant-explicit persistence contract for generic Project task assignments.
 *
 * Production implementations must make receipt lookup and saveIdempotently
 * tenant-scoped and make assignment + receipt creation atomic.
 */
public interface TenantScopedTaskAssignmentRepository {
    CompletionStage<TaskAssignment> save(TenantId tenantId, TaskAssignment assignment);

    /**
     * Resolves an existing receipt before external eligibility checks. A REPLAY
     * returns the original assignment; CONFLICT means the key was used for a
     * different canonical intent; ABSENT permits the caller to continue.
     */
    CompletionStage<TaskAssignmentIdempotencyLookup> findIdempotency(
            TenantId tenantId, UUID idempotencyKey, TaskAssignmentIntent intent);

    /**
     * Atomically persists an assignment and its receipt. Concurrent requests
     * for the same tenant/key/intent must converge on one stored assignment.
     */
    CompletionStage<TaskAssignment> saveIdempotently(
            TenantId tenantId, UUID idempotencyKey, TaskAssignment assignment);

    CompletionStage<Optional<TaskAssignment>> findById(
            TenantId tenantId, TaskAssignmentId assignmentId);

    CompletionStage<List<TaskAssignment>> findByTaskId(
            TenantId tenantId, ProjectTaskId taskId);

    CompletionStage<Void> deleteById(TenantId tenantId, TaskAssignmentId assignmentId);
}
