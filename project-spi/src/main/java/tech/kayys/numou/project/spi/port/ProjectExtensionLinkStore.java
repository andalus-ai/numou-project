package tech.kayys.numou.project.spi.port;

import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.spi.extension.ProjectExtensionReference;

import java.util.List;
import java.util.concurrent.CompletionStage;

/**
 * Port for storing links to extension-owned resources.
 *
 * Implementations must enforce uniqueness for
 * (projectId, extensionKey, resourceType, resourceId), scope access to
 * the trusted tenant execution context, and never cascade-delete
 * extension-owned resources when a Project link is removed.
 */
public interface ProjectExtensionLinkStore {

    CompletionStage<ProjectExtensionReference> save(
            ProjectExtensionReference reference
    );

    CompletionStage<List<ProjectExtensionReference>> findByProjectId(
            ProjectId projectId
    );

    CompletionStage<Boolean> remove(
            ProjectId projectId,
            String extensionKey,
            String resourceType,
            String resourceId
    );
}
