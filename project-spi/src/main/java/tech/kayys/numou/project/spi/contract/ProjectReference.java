package tech.kayys.numou.project.spi.contract;

import java.util.Objects;
import java.util.UUID;

/**
 * Stable cross-bounded-context reference to a Project.
 * Contains identifiers and a small display snapshot, never a domain entity.
 */
public record ProjectReference(
        UUID tenantId,
        UUID projectId,
        String projectNumber
) {
    public ProjectReference {
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(projectId, "projectId cannot be null");
        Objects.requireNonNull(projectNumber, "projectNumber cannot be null");
        if (projectNumber.isBlank()) {
            throw new IllegalArgumentException("projectNumber cannot be blank");
        }
        projectNumber = projectNumber.trim();
    }
}
