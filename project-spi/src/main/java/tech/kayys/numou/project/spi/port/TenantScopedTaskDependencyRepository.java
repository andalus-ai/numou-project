package tech.kayys.numou.project.spi.port;

import tech.kayys.numou.foundation.domain.tenant.TenantId;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.task.TaskDependency;
import tech.kayys.numou.project.domain.task.TaskDependencyId;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletionStage;

/** Tenant-explicit persistence contract for generic task dependency edges. */
public interface TenantScopedTaskDependencyRepository {
    CompletionStage<TaskDependency> save(TenantId tenantId, TaskDependency dependency);

    CompletionStage<Optional<TaskDependency>> findById(TenantId tenantId, TaskDependencyId dependencyId);

    CompletionStage<List<TaskDependency>> findByProjectId(TenantId tenantId, ProjectId projectId);

    CompletionStage<Void> deleteById(TenantId tenantId, TaskDependencyId dependencyId);
}
