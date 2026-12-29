package tech.kayys.numou.project.spi.assignment;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import tech.kayys.numou.project.domain.task.ResourceType;

import java.util.Objects;
import java.util.UUID;

/**
 * Context required to evaluate whether an external resource may be assigned.
 * Resource identity remains opaque to the Project bounded context.
 */
public record ResourceAssignmentEligibilityRequest(
        TenantId tenantId,
        String actorId,
        ProjectId projectId,
        ProjectTaskId taskId,
        ResourceType resourceType,
        UUID resourceId,
        String role) {

    public ResourceAssignmentEligibilityRequest {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(actorId, "actorId cannot be null");
        if (actorId.isBlank()) {
            throw new IllegalArgumentException("actorId cannot be blank");
        }
        Objects.requireNonNull(projectId, "projectId cannot be null");
        Objects.requireNonNull(taskId, "taskId cannot be null");
        Objects.requireNonNull(resourceType, "resourceType cannot be null");
        Objects.requireNonNull(resourceId, "resourceId cannot be null");
        if (role != null && role.isBlank()) {
            role = null;
        }
    }
}
