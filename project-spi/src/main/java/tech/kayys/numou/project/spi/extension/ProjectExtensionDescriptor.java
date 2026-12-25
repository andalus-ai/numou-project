package tech.kayys.numou.project.spi.extension;

import java.util.Objects;

/**
 * Public identity and compatibility metadata for an independently deployable
 * Project extension. The extension owns its specialist domain model and data.
 */
public record ProjectExtensionDescriptor(
        String extensionId,
        String displayName,
        String version
) {
    public ProjectExtensionDescriptor {
        extensionId = requireText(extensionId, "extensionId");
        displayName = requireText(displayName, "displayName");
        version = requireText(version, "version");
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
