package tech.kayys.numou.project.spi.extension;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Stable, transport-neutral identity and compatibility declaration for
 * an optional Project extension.
 */
public record ProjectExtensionDescriptor(
        String key,
        int contractVersion,
        String displayName
) {
    private static final Pattern KEY =
            Pattern.compile("[a-z][a-z0-9]*(?:[.-][a-z0-9]+)*");

    public ProjectExtensionDescriptor {
        key = requireText(key, "key");
        displayName = requireText(displayName, "displayName");
        if (!KEY.matcher(key).matches()) {
            throw new IllegalArgumentException(
                    "Extension key must be lowercase kebab/dotted notation"
            );
        }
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
