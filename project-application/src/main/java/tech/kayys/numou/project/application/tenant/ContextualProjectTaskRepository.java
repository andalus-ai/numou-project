package tech.kayys.numou.project.application.tenant;

import tech.kayys.numou.foundation.application.context.ExecutionContextProvider;
import tech.kayys.numou.project.domain.project.ProjectId;
import tech.kayys.numou.project.domain.task.ProjectTask;
import tech.kayys.numou.project.domain.task.ProjectTaskId;
import tech.kayys.numou.project.spi.port.ProjectTaskRepository;
import tech.kayys.numou.project.spi.port.TenantScopedProjectTaskRepository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletionStage;

/**
 * Bridges task handlers to tenant-explicit persistence using trusted runtime
 * execution context. Missing tenant context is a hard failure.
 */
public final class ContextualProjectTaskRepository implements ProjectTaskRepository {

    private final TenantScopedProjectTaskRepository delegate;
    private final ExecutionContextProvider executionContext;

    public ContextualProjectTaskRepository(
            TenantScopedProjectTaskRepository delegate,
            ExecutionContextProvider executionContext
    ) {
        this.delegate = Objects.requireNonNull(delegate, "delegate cannot be null");
        this.executionContext = Objects.requireNonNull(executionContext, "executionContext cannot be null");
    }

    @Override
    public CompletionStage<ProjectTask> save(ProjectTask task) {
        return delegate.save(executionContext.requireTenant(), Objects.requireNonNull(task));
    }

    @Override
    public CompletionStage<Optional<ProjectTask>> findById(ProjectTaskId id) {
        return delegate.findById(executionContext.requireTenant(), Objects.requireNonNull(id));
    }

    @Override
    public CompletionStage<Boolean> existsById(ProjectTaskId id) {
        return delegate.existsById(executionContext.requireTenant(), Objects.requireNonNull(id));
    }

    @Override
    public CompletionStage<List<ProjectTask>> findByProjectId(ProjectId projectId) {
        return delegate.findByProjectId(executionContext.requireTenant(), Objects.requireNonNull(projectId));
    }

    @Override
    public CompletionStage<Void> delete(ProjectTask task) {
        Objects.requireNonNull(task, "task cannot be null");
        return delegate.deleteById(executionContext.requireTenant(), task.id());
    }

    @Override
    public CompletionStage<Void> deleteById(ProjectTaskId id) {
        return delegate.deleteById(executionContext.requireTenant(), Objects.requireNonNull(id));
    }
}
