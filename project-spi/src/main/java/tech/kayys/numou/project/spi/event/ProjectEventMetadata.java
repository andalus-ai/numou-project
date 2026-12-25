package tech.kayys.numou.project.spi.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Required metadata for versioned events crossing a Numou bounded context.
 * causationId is optional for events without a preceding command/event.
 */
public record ProjectEventMetadata(
        UUID eventId,
        Instant occurredAt,
        UUID tenantId,
        String correlationId,
        String causationId,
        int schemaVersion
) {
    public ProjectEventMetadata {
        Objects.requireNonNull(eventId, "eventId cannot be null");
        Objects.requireNonNull(occurredAt, "occurredAt cannot be null");
        Objects.requireNonNull(tenantId, "tenantId cannot be null");
        Objects.requireNonNull(correlationId, "correlationId cannot be null");
        correlationId = correlationId.trim();
        if (correlationId.isEmpty()) {
            throw new IllegalArgumentException("correlationId cannot be blank");
        }
        if (causationId != null && causationId.isBlank()) {
            causationId = null;
        }
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion must be positive");
        }
    }
}
