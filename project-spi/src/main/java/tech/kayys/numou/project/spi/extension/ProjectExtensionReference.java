package tech.kayys.numou.project.spi.extension;

import tech.kayys.numou.project.domain.project.ProjectId;

import java.util.Objects;

/**
 * A reference from a generic Project to a resource owned by an optional
 * industry extension. The referenced resource's state and lifecycle are
 * never stored or managed by Project.
 */
public record ProjectExtensionReference(
        ProjectId projectId,
        String extensionKey,
        String resourceType,
        String resourceId,
        int contractVersion
) {
    public ProjectExtensionReference {
        Objects.requireNonNull(projectId, "projectId cannot be null");
        extensionKey = requireText(extensionKey, "extensionKey");
        resourceType = requireText(resourceType, "resourceType");
        resourceId = requireText(resourceId, "resourceId");
        if (contractVersion < 1) {
            throw new IllegalArgumentException(
                    "contractVersion must be greater than zero"
            );
        }
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field + " cannot be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be blank");
        }
        return value.trim();
    }
}
