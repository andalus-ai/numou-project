package tech.kayys.numou.project.spi.extension;

import java.util.Collection;

/**
 * Registration contract implemented by optional Project extensions.
 *
 * Implementations describe specialist types only. They own their specialist
 * aggregates, persistence and application services; Project Core must not
 * depend on an extension implementation.
 */
public interface ProjectExtension {

    ProjectExtensionDescriptor descriptor();

    Collection<WorkItemTypeDescriptor> workItemTypes();
}
