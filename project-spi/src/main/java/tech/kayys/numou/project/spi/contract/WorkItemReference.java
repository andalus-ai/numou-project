package tech.kayys.numou.project.spi.contract;

import java.util.Objects;
import java.util.UUID;

/**
 * Stable reference to a generic or extension-contributed work item.
 * Specialist details remain in the owning extension bounded context.
 */
public record WorkItemReference(
        UUID tenantId,
        UUID projectId,
        UUID workItemId,
        String typeKey,
        UUID parentWorkItemId
) {
    public WorkItemReference {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(projectId, "projectId cannot be null");
        Objects.requireNonNull(workItemId, "workItemId cannot be null");
        Objects.requireNonNull(typeKey, "typeKey cannot be null");
        typeKey = typeKey.trim();
        if (typeKey.isEmpty()) {
            throw new IllegalArgumentException("typeKey cannot be blank");
        }
        if (workItemId.equals(parentWorkItemId)) {
            throw new IllegalArgumentException("A work item cannot be its own parent");
        }
    }
}
