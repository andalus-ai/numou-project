package tech.kayys.numou.project.spi.port;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import tech.kayys.numou.project.domain.task.TaskAssignment;
import tech.kayys.numou.project.domain.task.TaskAssignmentId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionStage;

/** Tenant-explicit persistence contract for generic Project task assignments. */
public interface TenantScopedTaskAssignmentRepository {
    CompletionStage<TaskAssignment> save(TenantId tenantId, TaskAssignment assignment);
    CompletionStage<TaskAssignment> saveIdempotently(TenantId tenantId, UUID idempotencyKey, TaskAssignment assignment);
    CompletionStage<Optional<TaskAssignment>> findById(TenantId tenantId, TaskAssignmentId assignmentId);
    CompletionStage<List<TaskAssignment>> findByTaskId(TenantId tenantId, ProjectTaskId taskId);
    CompletionStage<Void> deleteById(TenantId tenantId, TaskAssignmentId assignmentId);
}
