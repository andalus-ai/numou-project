package tech.kayys.numou.project.spi.port;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.task.ProjectTask;
import tech.kayys.numou.project.domain.task.ProjectTaskId;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletionStage;

/**
 * Tenant-explicit persistence contract for generic project tasks.
 *
 * <p>Every operation, including project-based listing and deletion, must be
 * constrained by both tenant and resource identifiers. Implementations must
 * not infer tenant ownership from a project identifier supplied by a caller.</p>
 */
public interface TenantScopedProjectTaskRepository {

    CompletionStage<ProjectTask> save(TenantId tenantId, ProjectTask task);

    CompletionStage<Optional<ProjectTask>> findById(TenantId tenantId, ProjectTaskId taskId);

    CompletionStage<Boolean> existsById(TenantId tenantId, ProjectTaskId taskId);

    CompletionStage<List<ProjectTask>> findByProjectId(TenantId tenantId, ProjectId projectId);

    CompletionStage<Void> deleteById(TenantId tenantId, ProjectTaskId taskId);
}
