package tech.kayys.numou.project.application.assignment;

import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import tech.kayys.numou.project.domain.task.ResourceType;
import java.util.Objects;
import java.util.UUID;

/** Caller-supplied assignment intent and retry key; tenant/actor are not caller-controlled. */
public record AssignTaskResourceCommand(UUID idempotencyKey, ProjectId projectId, ProjectTaskId taskId,
        ResourceType resourceType, UUID resourceId, String role, Double plannedHours) {
    public AssignTaskResourceCommand {
        Objects.requireNonNull(idempotencyKey, "idempotencyKey cannot be null");
        Objects.requireNonNull(projectId, "projectId cannot be null");
        Objects.requireNonNull(taskId, "taskId cannot be null");
        Objects.requireNonNull(resourceType, "resourceType cannot be null");
        Objects.requireNonNull(resourceId, "resourceId cannot be null");
        if (role != null && role.isBlank()) role = null;
        if (plannedHours != null && (!Double.isFinite(plannedHours) || plannedHours < 0))
            throw new IllegalArgumentException("plannedHours must be finite and non-negative");
    }
}
