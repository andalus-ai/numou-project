package tech.kayys.numou.project.spi.port;

import tech.kayys.numou.foundation.domain.repository.Repository;
import tech.kayys.numou.project.domain.project.Project;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.project.ProjectNumber;

import java.util.Optional;
import java.util.concurrent.CompletionStage;

/**
 * Legacy identifier-only persistence port for the Project aggregate.
 *
 * <p>This contract is retained for source compatibility and single-tenant or
 * isolated test adapters. It is not safe as a production multi-tenant access
 * boundary. New multi-tenant application wiring must use
 * {@link TenantScopedProjectRepository} and must not expose this port directly
 * to tenant-facing handlers.</p>
 */
@Deprecated(forRemoval = false)
public interface ProjectRepository extends Repository<Project, ProjectId> {

    /**
     * Legacy unscoped business-key lookup. Prefer
     * {@link TenantScopedProjectRepository#findByNumber} for tenant-owned data.
     */
    @Deprecated(forRemoval = false)
    CompletionStage<Optional<Project>> findByNumber(ProjectNumber number);
}
