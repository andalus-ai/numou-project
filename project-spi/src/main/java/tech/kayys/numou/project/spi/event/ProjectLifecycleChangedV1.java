package tech.kayys.numou.project.spi.event;

import java.util.Objects;
import java.util.UUID;

/**
 * Integration event emitted when the generic Project lifecycle changes.
 * This is a versioned integration contract, distinct from internal domain events.
 */
public record ProjectLifecycleChangedV1(
        ProjectEventMetadata metadata,
        UUID projectId,
        String projectNumber,
        String lifecycleState
) {
    public static final String EVENT_TYPE = "numou.project.lifecycle-changed.v1";

    public ProjectLifecycleChangedV1 {
        Objects.requireNonNull(metadata, "metadata cannot be null");
        Objects.requireNonNull(projectId, "projectId cannot be null");
        projectNumber = requireText(projectNumber, "projectNumber");
        lifecycleState = requireText(lifecycleState, "lifecycleState");
        if (metadata.schemaVersion() != 1) {
            throw new IllegalArgumentException("Expected schema version 1");
        }
    }

    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name + " cannot be null");
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException(name + " cannot be blank");
        }
        return normalized;
    }
}
