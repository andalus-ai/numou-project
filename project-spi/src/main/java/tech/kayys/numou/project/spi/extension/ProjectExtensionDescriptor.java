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
    }
}
