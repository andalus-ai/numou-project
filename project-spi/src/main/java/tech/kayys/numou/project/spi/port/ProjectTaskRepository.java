package tech.kayys.numou.project.spi.port;

import tech.kayys.numou.foundation.domain.repository.Repository;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.task.ProjectTask;
import tech.kayys.numou.project.domain.task.ProjectTaskId;

import java.util.List;
import java.util.concurrent.CompletionStage;

/**
 * Legacy identifier-only persistence port for generic project tasks.
 *
 * <p>Retained for source compatibility and isolated test adapters. It is not
 * safe as a production multi-tenant access boundary. New multi-tenant
 * application wiring must use {@link TenantScopedProjectTaskRepository}.</p>
 */
@Deprecated(forRemoval = false)
public interface ProjectTaskRepository extends Repository<ProjectTask, ProjectTaskId> {

    /** Legacy unscoped listing. Prefer the tenant-explicit counterpart. */
    @Deprecated(forRemoval = false)
    CompletionStage<List<ProjectTask>> findByProjectId(ProjectId projectId);
}
