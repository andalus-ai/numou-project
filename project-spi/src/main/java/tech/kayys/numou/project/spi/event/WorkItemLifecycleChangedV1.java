package tech.kayys.numou.project.spi.event;

import java.util.Objects;
import java.util.UUID;

/**
 * Integration event for generic work-item lifecycle/progress changes.
 * Extension-specific events should be emitted by the extension that owns
 * the specialist work-item aggregate.
 */
public record WorkItemLifecycleChangedV1(
        ProjectEventMetadata metadata,
        UUID projectId,
        UUID workItemId,
        String typeKey,
        String lifecycleState,
        Integer progressPercentage
) {
    public static final String EVENT_TYPE = "numou.project.work-item-lifecycle-changed.v1";

    public WorkItemLifecycleChangedV1 {
        Objects.requireNonNull(metadata, "metadata cannot be null");
        Objects.requireNonNull(projectId, "projectId cannot be null");
        Objects.requireNonNull(workItemId, "workItemId cannot be null");
        typeKey = requireText(typeKey, "typeKey");
        lifecycleState = requireText(lifecycleState, "lifecycleState");
        if (metadata.schemaVersion() != 1) {
            throw new IllegalArgumentException("Expected schema version 1");
        }
        if (progressPercentage != null
                && (progressPercentage < 0 || progressPercentage > 100)) {
            throw new IllegalArgumentException(
                    "progressPercentage must be between 0 and 100");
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
