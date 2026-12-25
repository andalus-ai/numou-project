package tech.kayys.numou.project.spi.extension;

/**
 * Generic behaviors an extension's work-item type can participate in.
 * These are capabilities, not industry-specific work-item semantics.
 */
public enum WorkItemCapability {
    HIERARCHY,
    SCHEDULING,
    PROGRESS_TRACKING,
    ASSIGNMENT,
    DEPENDENCIES
}
