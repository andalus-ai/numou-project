package tech.kayys.numou.project.spi.assignment;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import java.util.Objects;

/** Trusted caller authorization context for a generic Project task assignment. */
public record TaskAssignmentAuthorizationRequest(TenantId tenantId, String actorId,
        ProjectId projectId, ProjectTaskId taskId) {
    public TaskAssignmentAuthorizationRequest {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        if (actorId == null || actorId.isBlank() || "anonymous".equals(actorId))
            throw new IllegalArgumentException("A trusted actor is required");
        Objects.requireNonNull(projectId, "projectId cannot be null");
        Objects.requireNonNull(taskId, "taskId cannot be null");
    }
}
