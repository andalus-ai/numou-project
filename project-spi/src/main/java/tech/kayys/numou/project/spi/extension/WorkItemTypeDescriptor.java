package tech.kayys.numou.project.spi.extension;

import java.util.Objects;
import java.util.Set;

/**
 * Declares a specialist work-item type contributed by a Project extension.
 * The extension remains authoritative for the type's specialist state.
 */
public record WorkItemTypeDescriptor(
        String typeKey,
        String displayName,
        String description,
        Set<WorkItemCapability> capabilities
) {
    public WorkItemTypeDescriptor {
        typeKey = requireText(typeKey, "typeKey");
        displayName = requireText(displayName, "displayName");
        description = description == null ? "" : description.trim();
        capabilities = capabilities == null
                ? Set.of()
                : Set.copyOf(capabilities);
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
